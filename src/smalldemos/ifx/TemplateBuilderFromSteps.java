package smalldemos.ifx;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class TemplateBuilderFromSteps {

    public static void main(String[] args) throws IOException {
        String inputPath = "./out/TraceProduct/StringManipulationDemos_demoDerived_METHOD_z3.txt";
        buildTemplatesFromSteps(inputPath);
    }

//    public static void buildTemplatesFromSteps(String inputPath) throws IOException {
//        List<String> lines = Files.readAllLines(Paths.get(inputPath));
//        String joined = String.join("\n", lines);
//        String[] blocks = joined.split("(?m)^---$");
//
//        List<String> templates = new ArrayList<>();
//        for (String block : blocks) {
//            block = block.trim();
//            if (!block.isEmpty()) {
//                templates.add(buildTemplateFromStep(block));
//            }
//        }
//
//        String filename = Paths.get(inputPath).getFileName().toString().replace(".txt", "");
//        Path output = Paths.get("./out/frame/" + filename + ".txt");
//        Files.createDirectories(output.getParent());
//        Files.write(output, templates, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
//
//        System.out.println(" 共生成 " + templates.size() + " 个模板，写入至 " + output);
//    }
//
//    private static String buildTemplateFromStep(String stepText) {
//        String method = extractLine(stepText, "Method signature:");
//        String pathID = extractStepID(stepText);
//        String pathCond = extractBlock(stepText, "Path condition:");
//        String locals = extractLocalVariables(stepText);
//        String heap = extractHeap(stepText);
//
//        StringBuilder sb = new StringBuilder();
//        sb.append("Method: ").append(extractMethodName(method)).append("\n\n");
//
////        if (stepText.contains("Variable[1]: Name: __PARAM[1]")) {
////            sb.append("──────────────────────────────────────\n");
////            sb.append("Input Variables:\n");
////            for (String line : stepText.split("\n")) {
////                if (line.trim().startsWith("Variable[1]:") || line.trim().startsWith("Variable[2]:")) {
////                    sb.append("  ").append(line.trim()).append("\n");
////                }
////            }
////        }
//
//        sb.append("──────────────────────────────────────\n\n");
//        sb.append("Path Branch: ").append(pathID).append("\n\n");
//
//        sb.append("Path condition:\n");
//        sb.append(pathCond).append("\n\n");
//
//        sb.append("Local Variables:\n");
//        sb.append(locals).append("\n\n");
//
//        sb.append(heap).append("\n");
//        sb.append("──────────────────────────────────────\n\n");
//
//        return sb.toString();
//    }

public static void buildTemplatesFromSteps(String inputPath) throws IOException {
    List<String> lines = Files.readAllLines(Paths.get(inputPath));
    String joined = String.join("\n", lines);
    String[] blocks = joined.split("(?m)^---$");

    List<String> templates = new ArrayList<>();

    // 1. 提取初始 step 的 input variable
    String inputVariables = "";
    if (blocks.length > 0) {
        inputVariables = extractLocalVariables(blocks[0].trim());
    }

    // 2. 处理后续 blocks（跳过第一个）
    for (int i = 1; i < blocks.length; i++) {
        String block = blocks[i].trim();
        if (!block.isEmpty()) {
            templates.add(buildTemplateFromStep(block, inputVariables));
        }
    }

    String filename = Paths.get(inputPath).getFileName().toString().replace(".txt", "");
    Path output = Paths.get("./out/frame/" + filename + ".txt");
    Files.createDirectories(output.getParent());
    Files.write(output, templates, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

    System.out.println("There are " + templates.size() + " templates, output file: " + output);
}

    private static String buildTemplateFromStep(String stepText, String inputVariables) {
        String method = extractLine(stepText, "Method signature:");
        String pathID = extractStepID(stepText);
        String pathCond = extractBlock(stepText, "Path condition:");
        String locals = extractLocalVariables(stepText);
        String heap = extractHeap(stepText);

        String heapSnapshot = extractHeapSnapshot(heap);

        StringBuilder sb = new StringBuilder();
        sb.append("Method: ").append(extractMethodName(method)).append("\n\n");

        sb.append("──────────────────────────────────────\n");
        sb.append("Input Variables:\n");
        sb.append(inputVariables).append("\n");

        sb.append("──────────────────────────────────────\n\n");
        sb.append("Path Branch: ").append(pathID).append("\n\n");

        sb.append("Path condition:\n");
        sb.append(pathCond).append("\n\n");

        sb.append("Local Variables:\n");
        sb.append(locals).append("\n\n");

        sb.append(heap).append("\n\n");

        sb.append("heap snapshot:\n").append(heapSnapshot).append("\n\n");
        sb.append("──────────────────────────────────────\n\n");

        return sb.toString();
    }


    private static String extractLine(String text, String prefix) {
        for (String line : text.split("\n")) {
            if (line.trim().startsWith(prefix)) {
                return line.trim();
            }
        }
        return "(not found)";
    }

    private static String extractLocalVariables(String text) {
        StringBuilder sb = new StringBuilder();
        boolean inBlock = false;
        for (String line : text.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("Local Variables:")) {
                inBlock = true;
                continue; // 跳过这一行
            }
            if (inBlock) {
                if (trimmed.startsWith("}")) break; // 到块结束
                if (trimmed.equals("{")) continue;  // 跳过开头的 {
                sb.append(line).append("\n");
            }
        }
        return sb.toString().trim();
    }


    private static String extractStepID(String text) {
        Pattern p = Pattern.compile("^\\.?\\d+(\\.\\d+)*\\[\\d+\\]", Pattern.MULTILINE);
        Matcher m = p.matcher(text);
        if (m.find()) return m.group();
        return "(unknown)";
    }

    private static String extractMethodName(String line) {
        int sigIdx = line.indexOf("Method signature:");
        if (sigIdx != -1) {
            line = line.substring(sigIdx + "Method signature:".length()).trim();
        }

        int colon = line.lastIndexOf(':');
        if (colon != -1) {
            String classPath = line.substring(0, colon).trim();
            String method = line.substring(colon + 1).trim();  // 从冒号后取整段
            classPath = classPath.replace('/', '.');
            return classPath + "." + method;
        }

        return "(method)";
    }




    private static String extractBlock(String text, String blockName) {
        String[] lines = text.split("\n");
        StringBuilder sb = new StringBuilder();
        boolean insideBlock = false;

        for (String line : lines) {
            if (line.trim().startsWith(blockName)) {
                insideBlock = true;
                continue;
            }

            // 下一个以 "Xyz:" 开头的部分表示新 block 的开始
            if (insideBlock && line.matches("^[A-Za-z ]+:.*")) {
                break;
            }

            if (insideBlock) {
                sb.append(line).append("\n");
            }
        }

        return sb.length() > 0 ? sb.toString().trim() : "(empty)";
    }


    private static String extractHeap(String text) {
        String[] lines = text.split("\n");
        StringBuilder sb = new StringBuilder();
        boolean insideHeap = false;

        for (String line : lines) {
            if (line.trim().startsWith("Heap:")) {
                insideHeap = true;
                sb.append(line).append("\n");
                continue;
            }

            if (insideHeap) {
                if (line.trim().startsWith("Stack:")) {
                    break;
                }
                sb.append(line).append("\n");
            }
        }

        return sb.length() > 0 ? sb.toString().trim() : "(empty)";
    }

    private static String extractHeapSnapshot(String heapText) {
        Map<String, List<String>> references = new LinkedHashMap<>();
        String currentObj = null;

        Pattern objectStart = Pattern.compile("^Object\\[\\d+]:");
        Pattern fieldToObject = Pattern.compile("Name: (\\S+),.*?Value: .*?== (Object\\[\\d+])");

        for (String line : heapText.split("\\r?\\n")) {
            line = line.trim();

            // 进入新 object 区块
            if (objectStart.matcher(line).find()) {
                currentObj = line.substring(0, line.length() - 1); // 去掉冒号
                references.put(currentObj, new ArrayList<>());
            }

            // 提取字段引用关系
            if (line.startsWith("Field[") && currentObj != null) {
                Matcher m = fieldToObject.matcher(line);
                if (m.find()) {
                    String fieldName = m.group(1);
                    String targetObj = m.group(2);
                    references.get(currentObj).add("." + fieldName + " → " + targetObj);
                }
            }

            // 提取数组索引引用关系（Items 区域）
            if (line.contains("-> Object[") && currentObj != null) {
                Matcher itemRef = Pattern.compile("-> (Object\\[\\d+])").matcher(line);
                if (itemRef.find()) {
                    references.get(currentObj).add(".[0] → " + itemRef.group(1)); // 简化为索引0
                }
            }
        }

        // 构建快照字符串
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, List<String>> entry : references.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                sb.append(entry.getKey()).append(":\n");
                for (String ref : entry.getValue()) {
                    sb.append("  ").append(ref).append("\n");
                }
                sb.append("\n");
            }
        }

        return sb.toString().trim();
    }

}
