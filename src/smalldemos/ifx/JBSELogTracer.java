package smalldemos.ifx;

import java.io.*;
import java.util.*;
import java.util.regex.*;

public class JBSELogTracer {

    public static List<PathResult> trace(String filePath, String target) {
        StringBuilder content = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        } catch (IOException e) {
            System.err.println("Failed to read file: " + filePath);
            e.printStackTrace();
            return Collections.emptyList();
        }

        String[] sections = content.toString().split("\\n(?=\\.1\\.\\d+\\[\\d+\\])");
        List<PathResult> results = new ArrayList<>();
        int pathCounter = 0;

        for (String section : sections) {
            String pathCondition = matchGroup(section, "Path condition:\\s+(.*?)\\n", Pattern.DOTALL);
            if (pathCondition == null) {
                pathCondition = "(unknown)";
            }

            List<String> targetValues = matchAllGroups(section, Pattern.quote(target) + ":.*?Value: (.*?) \\(type:");

            for (String targetValue : targetValues) {
                results.add(new PathResult("Path #" + pathCounter++, target, targetValue,
                        pathCondition.trim().replaceAll("\\s+", " ")));
            }
        }
//        for (String section : sections) {
//            String pathCondition = matchGroup(section, "Path condition:\\s+(.*?)\\n\\s+where:", Pattern.DOTALL);
//            if (pathCondition == null) {
//                // fallback to match when "where:" is not present
//                pathCondition = matchGroup(section, "Path condition:\\s+(.*?)\\n(?:Static store:|Heap:|Stack:)", Pattern.DOTALL);
//            }
//
//            String targetValue = matchGroup(section, Pattern.quote(target) + ":.*?Value: (.*?) \\(type: .*?\\)");
//
//            if (targetValue != null && pathCondition != null) {
//                results.add(new PathResult("Path #" + pathCounter++, target, targetValue,
//                        pathCondition.trim().replaceAll("\\s+", " ")));
//            }
//        }

        return results;
    }

    public static List<String> readSourceLines(String sourceFilePath) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(sourceFilePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            System.err.println("Failed to read source file: " + sourceFilePath);
            e.printStackTrace();
        }
        return lines;
    }


    private static String matchGroup(String text, String pattern, int flags) {
        Pattern p = Pattern.compile(pattern, flags);
        Matcher m = p.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }

    private static List<String> matchAllGroups(String text, String pattern) {
        Pattern p = Pattern.compile(pattern);
        Matcher m = p.matcher(text);
        List<String> matches = new ArrayList<>();
        while (m.find()) {
            matches.add(m.group(1).trim());
        }
        return matches;
    }

    private static String matchGroup(String text, String pattern) {
        return matchGroup(text, pattern, 0);
    }

    public static class PathResult {
        public final String pathLabel;
        public final String variableName;
        public final String value;
        public final String condition;

        public PathResult(String pathLabel, String variableName, String value, String condition) {
            this.pathLabel = pathLabel;
            this.variableName = variableName;
            this.value = value;
            this.condition = condition;
        }

        @Override
        public String toString() {
            return pathLabel + "\n  " + variableName + " = " + value + "\n  Path condition = " + condition + "\n";
        }
    }
}

