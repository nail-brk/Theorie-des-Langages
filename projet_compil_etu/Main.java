import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import org.antlr.v4.runtime.*;
import Asm.Program;
import RegisterAllocation.RegisterAllocator;

public class Main {
    public static void main(String[] args) throws IOException {
        String source = Files.readString(Path.of("input"), StandardCharsets.UTF_8);
        grammarTCLLexer lexer = new grammarTCLLexer(CharStreams.fromString(source));
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        grammarTCLParser parser = new grammarTCLParser(tokens);

        grammarTCLParser.MainContext tree = parser.main();

        TyperVisitor typer = new TyperVisitor();
        typer.visit(tree);
        CodeGenerator gen = new CodeGenerator(typer.getTypes());
        Program prog = gen.visit(tree);
        Program allocated = RegisterAllocator.allocate(prog);

        Files.writeString(Path.of("prog.asm"), allocated.toString(), StandardCharsets.UTF_8);
    }
}