package smalldemos.ifx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import java.io.*;
import java.nio.file.*;
import java.util.regex.*;

import java.io.*;
import java.nio.file.*;
import java.util.regex.*;

public class GraphvizGenerator {
    public static void main(String[] args) throws Exception {
        String inputPath = "./out/frame/StringManipulationDemos_demoDerived_METHOD_z3.txt";
        String outputPath = "./out/DotFile/dotFile.dot";

        String content = new String(Files.readAllBytes(Paths.get(inputPath)), "UTF-8");
        String[] blocks = content.split("Input Variables:");

        StringBuilder dot = new StringBuilder();
        dot.append("digraph JBSEPathTree {\n");
        dot.append("  node [shape=box, style=filled, fillcolor=lightblue];\n");
        dot.append("  \"Input Variables\" [label=\"Input Variables\", shape=ellipse, fillcolor=lightgreen];\n");

        for (int i = 1; i < blocks.length; i++) {
            String block = blocks[i];

            String pathId = extract(block, "Path Branch:\\s*(\\S+)", "Node" + i);
            String pathCond = extract(block, "Path condition:\\s*(.*?)Local Variables:", "").replace("\n", "\\n").replace("\"", "\\\"");
            String localVars = extract(block, "Local Variables:\\s*(.*?)Heap:", "").replace("\n", "\\n").replace("\"", "\\\"");
            String heap = extract(block, "Heap:\\s*\\{(.*?)\\}\\s*heap snapshot:", "").replace("\n", "\\n").replace("\"", "\\\"");
            String snapshot = extract(block, "heap snapshot:\\s*(.*?)──────────────────────────────────────", "").replace("\n", "\\n").replace("\"", "\\\"");

            String label = pathId + "\\n" + localVars;
            if (!heap.isEmpty()) {
                label += "\\n--- Heap ---\\n" + heap;
            }
            if (!snapshot.isEmpty()) {
                label += "\\n--- Heap Snapshot ---\\n" + snapshot;
            }

            dot.append("  \"" + pathId + "\" [label=\"" + label + "\"];\n");
            dot.append("  \"Input Variables\" -> \"" + pathId + "\" [label=\"" + pathCond + "\"];\n");
        }

        String explanationText = readExplanation("./out/DotFile/mapping.txt");
        dot.append("  explain [shape=plaintext, label=\"" + explanationText + "\", fontsize=10, fontname=\"Courier\"];\n");
        dot.append("  { rank = sink; explain; }\n");
        dot.append("  \"Input Variables\" -> explain [style=invis];\n");


        dot.append("}");

        Files.write(Paths.get(outputPath), dot.toString().getBytes("UTF-8"));
        System.out.println("DOT file generated at: " + outputPath);
    }

    private static String extract(String block, String patternStr, String fallback) {
        Pattern pattern = Pattern.compile(patternStr, Pattern.DOTALL);
        Matcher matcher = pattern.matcher(block);
        return matcher.find() ? matcher.group(1).trim() : fallback;
    }

    private static String readExplanation(String path) throws IOException {
        List<String> lines = Files.readAllLines(Paths.get(path));
        return String.join("\\l", lines) + "\\l";  // 注意：Graphviz 中每行用 \l 结尾表示左对齐的换行
    }

}

