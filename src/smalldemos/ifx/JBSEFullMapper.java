package smalldemos.ifx;

import javassist.ClassPool;
import javassist.CtClass;
import javassist.CtMethod;
import javassist.bytecode.MethodInfo;
import javassist.bytecode.LocalVariableAttribute;
import javassist.bytecode.CodeAttribute;

import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.lang.System.out;

public class JBSEFullMapper {

    /**
     * 从 JBSE 日志里提取 Frame[id] → 方法签名 的映射。
     * 兼容两种情况：
     * 1. 顶层 state 块之后紧跟的 Method signature（对应 Frame[0]）。
     * 2. Stack 里显式的 Frame[n]: { … Method signature: … }。
     */
    public static Map<Integer,String> buildFrameMap(Path logPath) throws IOException {
        List<String> lines = Files.readAllLines(logPath);
        Map<Integer,String> frameMap = new LinkedHashMap<>();

        // 匹配顶层 Method signature 行
        Pattern topSig = Pattern.compile("^Method signature:\\s*(\\S+)");
        // 匹配 Stack 里的 Frame[n]:
        Pattern frameLine = Pattern.compile("^\\s*Frame\\[(\\d+)]\\s*:");
        // 匹配该块内的 Method signature 行
        Pattern innerSig = Pattern.compile("\\s*Method signature:\\s*(\\S+)");

        // 第一遍：找顶层那个顶端的 Method signature，映射到 Frame[0]
        for (int i = 0; i < lines.size(); i++) {
            Matcher m = topSig.matcher(lines.get(i));
            if (m.find()) {
                frameMap.put(0, m.group(1));
                break;
            }
        }

        // 第二遍：扫描 Stack 块里的 Frame[n] → 往下几行找 innerSig
        for (int i = 0; i < lines.size(); i++) {
            Matcher fm = frameLine.matcher(lines.get(i));
            if (fm.find()) {
                int fid = Integer.parseInt(fm.group(1));
                // 在接下来的几行里找 Method signature
                for (int j = i + 1; j < Math.min(i + 6, lines.size()); j++) {
                    Matcher sm = innerSig.matcher(lines.get(j));
                    if (sm.find()) {
                        frameMap.put(fid, sm.group(1));
                        break;
                    }
                }
            }
        }
        return frameMap.isEmpty() ? null : frameMap;
    }


    /**
     * 2. 反射读取 Field[i] → 字段名 映射（按 getDeclaredFields() 顺序）
     */
    public static Map<Integer,String> buildFieldMap(String className) throws Exception {
        Class<?> cls = Class.forName(className);
        Field[] fields = cls.getDeclaredFields();
        //if (fields.length == 0) return null;
        Map<Integer,String> fieldMap = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i++) {
            fieldMap.put(i, fields[i].getName());
        }
        return fieldMap.isEmpty() ? null : fieldMap;
    }

    /**
     * 3. 用 Javassist 读取每个方法的 LocalVariableTable：Variable[slot] → 变量名
     */
    public static Map<String, Map<Integer,String>> buildVariableMap(String className) throws Exception {
        ClassPool pool = ClassPool.getDefault();
        CtClass cc = pool.get(className);

        Map<String, Map<Integer,String>> allMethodsMap = new LinkedHashMap<>();

        for (CtMethod method : cc.getDeclaredMethods()) {
            MethodInfo mi = method.getMethodInfo();
            CodeAttribute codeAttr = mi.getCodeAttribute();
            if (codeAttr == null) continue;

            LocalVariableAttribute table =
                    (LocalVariableAttribute) codeAttr.getAttribute(LocalVariableAttribute.tag);
            if (table == null) continue;

            Map<Integer,String> slotMap = new TreeMap<>();
            for (int i = 0; i < table.tableLength(); i++) {
                String varName = table.variableName(i);
                int slot     = table.index(i);
                // 过滤 this
                if ("this".equals(varName) && slot == 0) continue;
                slotMap.put(slot, varName);
            }
            // 方法唯一标识：方法名 + 描述符
            String methodKey = method.getName() + mi.getDescriptor();
            allMethodsMap.put(methodKey, slotMap);
        }

        return allMethodsMap.isEmpty() ? null : allMethodsMap;
    }

    /**
     * 4. 从日志里提取每个 Frame[f] 下的 Object 引用：
     *    Variable[s]: … Object[id] … → 统一叫 Object[id]
     */
    public static Map<Integer, Map<Integer,String>> buildObjectMap(Path logPath) throws Exception {
        List<String> lines = Files.readAllLines(logPath);
        Map<Integer, Map<Integer,String>> objMap = new LinkedHashMap<>();

        // 用前面定好的 frameMap 顺序来遍历，这里直接按上面 buildFrameMap 的逻辑重复一次
        Pattern frameLine = Pattern.compile("^\\s*Frame\\[(\\d+)]");
        Pattern objLine   = Pattern.compile("Variable\\[(\\d+)][^\\n]*Object\\[(\\d+)]");

        Integer currentFrame = null;
        for (String line : lines) {
            Matcher fm = frameLine.matcher(line);
            if (fm.find()) {
                currentFrame = Integer.parseInt(fm.group(1));
                objMap.putIfAbsent(currentFrame, new LinkedHashMap<>());
                continue;
            }
            if (currentFrame != null) {
                Matcher om = objLine.matcher(line);
                if (om.find()) {
                    int slot = Integer.parseInt(om.group(1));
                    String objId = om.group(2);
                    objMap.get(currentFrame).put(slot, "Object[" + objId + "]");
                }
            }
        }
        return objMap.isEmpty() ? null : objMap;
    }


    public static void run(String binaryName, String filePath) throws Exception {
        PrintStream fileOut = new PrintStream("./out/DotFile/mapping.txt", "UTF-8");
        System.setOut(fileOut);

        String targetClass = binaryName;
        Path   jbseLog     = Paths.get(filePath);

        Map<Integer,String> frameMap = buildFrameMap(jbseLog);
        Map<Integer,String> fieldMap = buildFieldMap(targetClass);
        Map<String,Map<Integer,String>> varMap = buildVariableMap(targetClass);
        Map<Integer,Map<Integer,String>> objMap = buildObjectMap(jbseLog);

        // 打印验证
        out.println("=== Frame Map ===");
        if (frameMap == null) {
            out.println("Frame Map is null (no frames found)");
        }
        else frameMap.forEach((f,s) -> out.printf("Frame[%d] -> %s%n", f, s));

        out.println("\n=== Field Map ===");
        if (fieldMap == null) {
            out.println("Field Map is null (no fields in class)");
        }
        else fieldMap.forEach((i,n) -> out.printf("Field[%d] -> %s%n", i, n));

        out.println("\n=== Variable Map ===");
        if (varMap == null) {
            out.println("Variable Map is null (no local variables)");
        }
        else{
            varMap.forEach((sig,slots) -> {
                out.printf("Method %s:%n", sig);
                slots.forEach((slot,name) ->
                        out.printf("  Variable[%d] -> %s%n", slot, name));
            });
        }


        out.println("\n=== Object Map ===");
        if (objMap == null) {
            out.println("Object Map is null (no object refs)");
        }
        else{
            objMap.forEach((f,map) -> {
                out.printf("Frame[%d]:%n", f);
                if (map == null || map.isEmpty()) {
                    out.println("  <no objects>");
                }else{
                    map.forEach((slot,objName) ->
                            out.printf("  Variable[%d] -> %s%n", slot, objName));
                }
            });
        }

        fileOut.close();



//        // 举例映射
//        int exampleFrame = 0, exampleVar = 1;
//        String rawSig = frameMap.get(exampleFrame);
//        if (rawSig == null) {
//            System.err.println("Warning: Frame[" + exampleFrame + "] 未找到");
//        }
//        else {
//            String[] parts = rawSig.split(":");
//            if (parts.length != 3) {
//                System.err.println("不能解析签名: " + rawSig);
//            }
//            else {
//                String methodKey = parts[2] + parts[1];  // methodName + descriptor
//                Map<Integer,String> slots = varMap.get(methodKey);
//                if (slots == null) {
//                    System.err.println("方法 " + methodKey + " 没有变量映射");
//                }
//                else {
//                    String varName = slots.get(exampleVar);
//                    System.out.printf(
//                            "Example: Frame[%d] Variable[%d] -> %s in %s%n",
//                            exampleFrame, exampleVar, varName, methodKey
//                    );
//                }
//            }
//        }
    }

}
