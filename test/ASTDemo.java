import astextractor.ASTExtractor;
import astextractor.ASTExtractorProperties;

import java.nio.file.Files;
import java.nio.file.Paths;          // ← 注意这里
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

public class ASTDemo {
    public static void main(String[] args) throws Exception {
        // 从 classpath 加载 properties
        ASTExtractorProperties.setProperties("ASTExtractor.properties");

        // 要解析的源文件
        String source = "src/smalldemos/ifx/DemoExplicitReturn.java";

        // 解析成 JSON
        String ast = ASTExtractor.parseFile(source, "JSON");

        // 改用 Paths.get(...)，兼容 Java8
        Path outFile = Paths.get("out", "DemoExplicitReturn_ASTExtractor.txt");

        // 确保目录存在
        Files.createDirectories(outFile.getParent());

        // 写入文件
        Files.write(outFile, ast.getBytes(StandardCharsets.UTF_8));

        System.out.println("✔ AST 已写入: " + outFile.toAbsolutePath());
    }
}
