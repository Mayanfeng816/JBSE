package smalldemos.ifx;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class JBSETemplateExtractor {

    static class Step {
        String header;
        String body;
        Step(String header, String body) {
            this.header = header;
            this.body = body;
        }
    }

//    public static void Extractor(String logPath) throws IOException {
//        String logContent = new String(Files.readAllBytes(Paths.get(logPath)), StandardCharsets.UTF_8);
//        List<Step> steps = extractSteps(logContent);
//
//        List<String> templates = new ArrayList<>();
//        for (int i = 0; i < steps.size(); i++) {
//            Step current = steps.get(i);
//            if (current.body.contains("Leaf state")) {
//                if (current.body.contains("raised exception:")) {
//                    // 直接保存这个 leaf state
//                    String template = current.header + "\n" + current.body;
//                    templates.add(template);
//                } else if (i > 0) {
//                    // 否则找前一个 step
//                    Step pre = steps.get(i - 1);
//                    String template = pre.header + "\n" + pre.body;
//                    templates.add(template);
//                }
//            }
//        }
//
//        String fileName = Paths.get(logPath).getFileName().toString();
//        String outputName = fileName.replaceAll("\\.txt$", "");
//        Path outPath = Paths.get("./out/TraceProduct/" + outputName + ".txt");
//        Files.createDirectories(outPath.getParent());
//        Files.write(outPath, joinWithSeparator(templates, "\n\n---\n\n").getBytes(StandardCharsets.UTF_8));
//
//        System.out.println("提取完成，共 " + templates.size() + " 个模板，输出文件：" + outPath);
//    }

    public static void Extractor(String logPath) throws IOException {
        String logContent = new String(Files.readAllBytes(Paths.get(logPath)), StandardCharsets.UTF_8);
        List<Step> steps = extractSteps(logContent);

        List<String> templates = new ArrayList<>();

        // 加入最前面的初始 step（第一个 step）
        if (!steps.isEmpty()) {
            Step initial = steps.get(0);
            templates.add(0, initial.header + "\n" + initial.body);  // 插入列表最前面
        }

        for (int i = 0; i < steps.size(); i++) {
            Step current = steps.get(i);
            if (current.body.contains("Leaf state")) {
                if (current.body.contains("raised exception:")) {
                    templates.add(current.header + "\n" + current.body);
                } else if (i > 0) {
                    Step pre = steps.get(i - 1);
                    templates.add(pre.header + "\n" + pre.body);
                }
            }
        }

        String fileName = Paths.get(logPath).getFileName().toString();
        String outputName = fileName.replaceAll("\\.txt$", "");
        Path outPath = Paths.get("./out/TraceProduct/" + outputName + ".txt");
        Files.createDirectories(outPath.getParent());

        Files.write(outPath, joinWithSeparator(templates, "\n\n---\n\n").getBytes(StandardCharsets.UTF_8));

        System.out.println("Extractor, there are " + templates.size() + " templates (include step), output file: " + outPath);
    }


    private static List<Step> extractSteps(String text) {
        List<Step> steps = new ArrayList<>();
        String[] lines = text.split("\\r?\\n");

        String currentHeader = null;
        StringBuilder currentBody = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();

            // 以 .1.2[7] 这类格式开头的新 step
            if (trimmed.matches("^\\.\\d+(?:\\.\\d+)*\\[\\d+\\]$")) {
                // 保存上一个 step
                if (currentHeader != null) {
                    steps.add(new Step(currentHeader, currentBody.toString().trim()));
                }
                currentHeader = trimmed;
                currentBody = new StringBuilder();
            } else if (currentHeader != null) {
                // 当前 step 的内容追加
                currentBody.append(line).append("\n");
            }
        }

        // 最后一个 step
        if (currentHeader != null) {
            steps.add(new Step(currentHeader, currentBody.toString().trim()));
        }

        return steps;
    }


    private static String joinWithSeparator(List<String> list, String separator) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            sb.append(list.get(i));
            if (i < list.size() - 1) {
                sb.append(separator);
            }
        }
        return sb.toString();
    }

    public static void main(String[] args) throws IOException {
        Extractor("./out/StringManipulationDemos_demoDerived_METHOD_z3.txt");
    }
}
