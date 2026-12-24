import java.util.*;
import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;
import Asm.*;
import Type.*;

public class CodeGenerator extends AbstractParseTreeVisitor<Program> implements grammarTCLVisitor<Program> {

    private final Map<UnknownType, Type> types;
    private final Deque<Map<String, Integer>> varScopes = new ArrayDeque<>();
    private final Deque<Map<String, Type>> typeScopes = new ArrayDeque<>();
    private final Map<String, Integer> functionArity = new HashMap<>();

    private int nextReg = 1000;
    private int labelCounter = 0;
    private int lastReg = 0;
    private int heapReg;
    private String currentFunctionEndLabel = null;

    // Conventions registres : R0=0, R29/R30=spill (Wail), R31=SP
    private static final int REG_ZERO = 0;
    private static final int REG_SP = 31;
    private static final int REG_RET_VAL = 900;

    public CodeGenerator(Map<UnknownType, Type> types) {
        this.types = types;
    }

    private int newReg() { return nextReg++; }
    private String newLabel(String prefix) { return prefix + "_" + (labelCounter++); }

    private void attachLabel(Program p, String label) {
        if (label == null || label.isEmpty()) return;
        if (p.getInstructions().isEmpty()) {
            p.addInstruction(new UALi(label, UALi.Op.ADD, REG_ZERO, REG_ZERO, 0));
        } else {
            p.getInstructions().get(0).setLabel(label);
        }
    }

    private void pushScope() {
        varScopes.push(new HashMap<>());
        typeScopes.push(new HashMap<>());
    }

    private void popScope() {
        varScopes.pop();
        typeScopes.pop();
    }

    private Integer lookupVarReg(String name) {
        for (Map<String, Integer> s : varScopes) {
            if (s.containsKey(name)) return s.get(name);
        }
        return null;
    }

    private Type lookupVarType(String name) {
        for (Map<String, Type> s : typeScopes) {
            if (s.containsKey(name)) return s.get(name);
        }
        return null;
    }

    private int emitZero(Program p) {
        int r = newReg();
        p.addInstruction(new UALi(UALi.Op.ADD, r, REG_ZERO, 0));
        return r;
    }

    // --- Programme & fonctions ---

    @Override
    public Program visitMain(grammarTCLParser.MainContext ctx) {
        Program prog = new Program();
        pushScope();

        heapReg = newReg();
        prog.addInstruction(new UALi(UALi.Op.ADD, REG_SP, REG_ZERO, 65535));
        prog.addInstruction(new UALi(UALi.Op.ADD, heapReg, REG_ZERO, 1));
        prog.addInstruction(new JumpCall(JumpCall.Op.JMP, "fct_main"));

        for (grammarTCLParser.Decl_fctContext fct : ctx.decl_fct()) {
            functionArity.put(fct.VAR(0).getText(), fct.VAR().size() - 1);
            prog.addInstructions(visit(fct));
        }

        Program mainBody = emitFunctionBody(
            "main",
            Collections.emptyList(),
            Collections.emptyList(),
            ctx.core_fct(),
            true
        );
        prog.addInstructions(mainBody);

        popScope();
        return prog;
    }

    @Override
    public Program visitDecl_fct(grammarTCLParser.Decl_fctContext ctx) {
        String fname = ctx.VAR(0).getText();
        List<String> paramNames = new ArrayList<>();
        List<Type> paramTypes = new ArrayList<>();
        for (int i = 1; i < ctx.VAR().size(); i++) {
            paramNames.add(ctx.VAR(i).getText());
            paramTypes.add(parseTypeCtx(ctx.type(i)));
        }
        return emitFunctionBody(fname, paramNames, paramTypes, ctx.core_fct(), false);
    }

    private Program emitFunctionBody(
        String fname,
        List<String> params,
        List<Type> paramTypes,
        grammarTCLParser.Core_fctContext core,
        boolean isMain
    ) {
        Program body = new Program();
        pushScope();

        String entryLabel = "fct_" + fname;
        String prevEnd = currentFunctionEndLabel;
        currentFunctionEndLabel = "end_fct_" + fname;

        // Reception des parametres (hook a synchroniser avec Wail)
        for (int i = 0; i < params.size(); i++) {
            int pReg = newReg();
            varScopes.peek().put(params.get(i), pReg);
            typeScopes.peek().put(params.get(i), paramTypes.get(i));
            body.addInstruction(new Mem(Mem.Op.LD, pReg, REG_SP));
        }

        for (grammarTCLParser.InstrContext ic : core.instr()) {
            body.addInstructions(visit(ic));
        }

        // Return final obligatoire de core_fct
        body.addInstructions(visit(core.expr()));
        body.addInstruction(new UAL(UAL.Op.OR, REG_RET_VAL, lastReg, REG_ZERO));

        Program endInstr = new Program();
        if (isMain) {
            endInstr.addInstruction(new Stop());
        } else {
            endInstr.addInstruction(new Ret());
        }
        attachLabel(endInstr, currentFunctionEndLabel);
        body.addInstructions(endInstr);

        attachLabel(body, entryLabel);

        currentFunctionEndLabel = prevEnd;
        popScope();
        return body;
    }

    @Override
    public Program visitCore_fct(grammarTCLParser.Core_fctContext ctx) {
        Program p = new Program();
        for (grammarTCLParser.InstrContext ic : ctx.instr()) {
            p.addInstructions(visit(ic));
        }
        p.addInstructions(visit(ctx.expr()));
        return p;
    }

    // --- Types ---

    @Override
    public Program visitBase_type(grammarTCLParser.Base_typeContext ctx) {
        return new Program();
    }

    @Override
    public Program visitTab_type(grammarTCLParser.Tab_typeContext ctx) {
        return new Program();
    }

    // --- Litteraux & variables ---

    @Override
    public Program visitInteger(grammarTCLParser.IntegerContext ctx) {
        Program p = new Program();
        int r = newReg();
        p.addInstruction(new UALi(UALi.Op.ADD, r, REG_ZERO, Integer.parseInt(ctx.getText())));
        lastReg = r;
        return p;
    }

    @Override
    public Program visitBoolean(grammarTCLParser.BooleanContext ctx) {
        Program p = new Program();
        int r = newReg();
        p.addInstruction(new UALi(UALi.Op.ADD, r, REG_ZERO, "true".equals(ctx.getText()) ? 1 : 0));
        lastReg = r;
        return p;
    }

    @Override
    public Program visitVariable(grammarTCLParser.VariableContext ctx) {
        Integer reg = lookupVarReg(ctx.getText());
        if (reg == null) throw new IllegalStateException("Variable non declaree : " + ctx.getText());
        lastReg = reg;
        return new Program();
    }

    @Override
    public Program visitBrackets(grammarTCLParser.BracketsContext ctx) {
        return visit(ctx.expr());
    }

    // --- Operateurs unaires & UAL ---

    @Override
    public Program visitOpposite(grammarTCLParser.OppositeContext ctx) {
        Program p = new Program();
        p.addInstructions(visit(ctx.expr()));
        int r = newReg();
        p.addInstruction(new UAL(UAL.Op.SUB, r, REG_ZERO, lastReg));
        lastReg = r;
        return p;
    }

    @Override
    public Program visitNegation(grammarTCLParser.NegationContext ctx) {
        Program p = new Program();
        p.addInstructions(visit(ctx.expr()));
        int r = newReg();
        p.addInstruction(new UALi(UALi.Op.XOR, r, lastReg, 1));
        lastReg = r;
        return p;
    }

    @Override
    public Program visitMultiplication(grammarTCLParser.MultiplicationContext ctx) {
        UAL.Op op = switch (ctx.op.getType()) {
            case grammarTCLParser.MUL -> UAL.Op.MUL;
            case grammarTCLParser.DIV -> UAL.Op.DIV;
            default -> UAL.Op.MOD;
        };
        return emitBinaryUAL(op, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public Program visitAddition(grammarTCLParser.AdditionContext ctx) {
        UAL.Op op = (ctx.op.getType() == grammarTCLParser.ADD) ? UAL.Op.ADD : UAL.Op.SUB;
        return emitBinaryUAL(op, ctx.expr(0), ctx.expr(1));
    }

    private Program emitBinaryUAL(UAL.Op op, grammarTCLParser.ExprContext lhs, grammarTCLParser.ExprContext rhs) {
        Program p = new Program();
        p.addInstructions(visit(lhs));
        int rLeft = lastReg;
        p.addInstructions(visit(rhs));
        int rRight = lastReg;
        int dest = newReg();
        p.addInstruction(new UAL(op, dest, rLeft, rRight));
        lastReg = dest;
        return p;
    }

    // --- Comparaisons & logique (resultat 0/1) ---

    @Override
    public Program visitComparison(grammarTCLParser.ComparisonContext ctx) {
        CondJump.Op jumpTrue = switch (ctx.op.getType()) {
            case grammarTCLParser.INF -> CondJump.Op.JINF;
            case grammarTCLParser.INFEQ -> CondJump.Op.JIEQ;
            case grammarTCLParser.SUP -> CondJump.Op.JSUP;
            default -> CondJump.Op.JSEQ;
        };
        return emitPredicate(jumpTrue, ctx.expr(0), ctx.expr(1));
    }

    @Override
    public Program visitEquality(grammarTCLParser.EqualityContext ctx) {
        CondJump.Op jumpTrue = (ctx.op.getType() == grammarTCLParser.EQUALS)
            ? CondJump.Op.JEQU
            : CondJump.Op.JNEQ;
        return emitPredicate(jumpTrue, ctx.expr(0), ctx.expr(1));
    }

    private Program emitPredicate(CondJump.Op jumpTrue, grammarTCLParser.ExprContext lhs, grammarTCLParser.ExprContext rhs) {
        Program p = new Program();
        String lTrue = newLabel("cmp_true");
        String lEnd = newLabel("cmp_end");

        p.addInstructions(visit(lhs));
        int rLeft = lastReg;
        p.addInstructions(visit(rhs));
        int rRight = lastReg;
        int dest = newReg();

        p.addInstruction(new CondJump(jumpTrue, rLeft, rRight, lTrue));
        p.addInstruction(new UALi(UALi.Op.ADD, dest, REG_ZERO, 0));
        p.addInstruction(new JumpCall(JumpCall.Op.JMP, lEnd));

        Program trueBranch = new Program();
        trueBranch.addInstruction(new UALi(UALi.Op.ADD, dest, REG_ZERO, 1));
        attachLabel(trueBranch, lTrue);
        p.addInstructions(trueBranch);

        Program endBranch = new Program();
        endBranch.addInstruction(new UALi(UALi.Op.ADD, dest, dest, 0));
        attachLabel(endBranch, lEnd);
        p.addInstructions(endBranch);

        lastReg = dest;
        return p;
    }

    @Override
    public Program visitAnd(grammarTCLParser.AndContext ctx) {
        Program p = new Program();
        String lFalse = newLabel("and_false");
        String lEnd = newLabel("and_end");
        int zero = emitZero(p);
        int dest = newReg();

        p.addInstructions(visit(ctx.expr(0)));
        p.addInstruction(new CondJump(CondJump.Op.JEQU, lastReg, zero, lFalse));
        p.addInstructions(visit(ctx.expr(1)));
        p.addInstruction(new CondJump(CondJump.Op.JEQU, lastReg, zero, lFalse));
        p.addInstruction(new UALi(UALi.Op.ADD, dest, REG_ZERO, 1));
        p.addInstruction(new JumpCall(JumpCall.Op.JMP, lEnd));

        Program falseBranch = new Program();
        falseBranch.addInstruction(new UALi(UALi.Op.ADD, dest, REG_ZERO, 0));
        attachLabel(falseBranch, lFalse);
        p.addInstructions(falseBranch);

        Program endBranch = new Program();
        endBranch.addInstruction(new UALi(UALi.Op.ADD, dest, dest, 0));
        attachLabel(endBranch, lEnd);
        p.addInstructions(endBranch);

        lastReg = dest;
        return p;
    }

    @Override
    public Program visitOr(grammarTCLParser.OrContext ctx) {
        Program p = new Program();
        String lTrue = newLabel("or_true");
        String lEnd = newLabel("or_end");
        int zero = emitZero(p);
        int dest = newReg();

        p.addInstructions(visit(ctx.expr(0)));
        p.addInstruction(new CondJump(CondJump.Op.JNEQ, lastReg, zero, lTrue));
        p.addInstructions(visit(ctx.expr(1)));
        p.addInstruction(new CondJump(CondJump.Op.JNEQ, lastReg, zero, lTrue));
        p.addInstruction(new UALi(UALi.Op.ADD, dest, REG_ZERO, 0));
        p.addInstruction(new JumpCall(JumpCall.Op.JMP, lEnd));

        Program trueBranch = new Program();
        trueBranch.addInstruction(new UALi(UALi.Op.ADD, dest, REG_ZERO, 1));
        attachLabel(trueBranch, lTrue);
        p.addInstructions(trueBranch);

        Program endBranch = new Program();
        endBranch.addInstruction(new UALi(UALi.Op.ADD, dest, dest, 0));
        attachLabel(endBranch, lEnd);
        p.addInstructions(endBranch);

        lastReg = dest;
        return p;
    }

    // --- Instructions ---

    @Override
    public Program visitDeclaration(grammarTCLParser.DeclarationContext ctx) {
        Program p = new Program();
        String name = ctx.VAR().getText();
        int r = newReg();
        varScopes.peek().put(name, r);
        typeScopes.peek().put(name, parseTypeCtx(ctx.type()));

        if (ctx.expr() != null) {
            p.addInstructions(visit(ctx.expr()));
            p.addInstruction(new UAL(UAL.Op.OR, r, lastReg, REG_ZERO));
        }
        return p;
    }

    @Override
    public Program visitAssignment(grammarTCLParser.AssignmentContext ctx) {
        Program p = new Program();
        String name = ctx.VAR().getText();
        Integer reg = lookupVarReg(name);
        if (reg == null) throw new IllegalStateException("Variable non declaree : " + name);

        List<grammarTCLParser.ExprContext> exprs = ctx.expr();
        grammarTCLParser.ExprContext rhs = exprs.get(exprs.size() - 1);
        p.addInstructions(visit(rhs));

        if (exprs.size() == 1) {
            p.addInstruction(new UAL(UAL.Op.OR, reg, lastReg, REG_ZERO));
        } else {
            throw new UnsupportedOperationException("Affectation tableau a completer avec la convention tas");
        }
        return p;
    }

    @Override
    public Program visitPrint(grammarTCLParser.PrintContext ctx) {
        Program p = new Program();
        String name = ctx.VAR().getText();
        Integer reg = lookupVarReg(name);
        if (reg == null) throw new IllegalStateException("Variable non declaree : " + name);

        Type t = lookupVarType(name);
        if (t instanceof ArrayType) {
            throw new UnsupportedOperationException("print tableau a completer");
        }
        p.addInstruction(new IO(IO.Op.PRINT, reg));
        return p;
    }

    @Override
    public Program visitBlock(grammarTCLParser.BlockContext ctx) {
        Program p = new Program();
        pushScope();
        for (grammarTCLParser.InstrContext ic : ctx.instr()) {
            p.addInstructions(visit(ic));
        }
        popScope();
        return p;
    }

    @Override
    public Program visitIf(grammarTCLParser.IfContext ctx) {
        Program p = new Program();
        boolean hasElse = ctx.instr().size() > 1;
        String lElse = newLabel("else");
        String lEnd = newLabel("endif");
        int zero = emitZero(p);

        p.addInstructions(visit(ctx.expr()));
        p.addInstruction(new CondJump(CondJump.Op.JEQU, lastReg, zero, hasElse ? lElse : lEnd));

        p.addInstructions(visit(ctx.instr(0)));
        if (hasElse) {
            p.addInstruction(new JumpCall(JumpCall.Op.JMP, lEnd));
            Program elseP = visit(ctx.instr(1));
            attachLabel(elseP, lElse);
            p.addInstructions(elseP);
        }

        Program endP = new Program();
        endP.addInstruction(new UALi(UALi.Op.ADD, REG_ZERO, REG_ZERO, 0));
        attachLabel(endP, lEnd);
        p.addInstructions(endP);
        return p;
    }

    @Override
    public Program visitWhile(grammarTCLParser.WhileContext ctx) {
        Program p = new Program();
        String lCond = newLabel("while_cond");
        String lEnd = newLabel("while_end");
        int zero = emitZero(p);

        Program condP = new Program();
        condP.addInstructions(visit(ctx.expr()));
        attachLabel(condP, lCond);
        p.addInstructions(condP);

        p.addInstruction(new CondJump(CondJump.Op.JEQU, lastReg, zero, lEnd));
        p.addInstructions(visit(ctx.instr()));
        p.addInstruction(new JumpCall(JumpCall.Op.JMP, lCond));

        Program endP = new Program();
        endP.addInstruction(new UALi(UALi.Op.ADD, REG_ZERO, REG_ZERO, 0));
        attachLabel(endP, lEnd);
        p.addInstructions(endP);
        return p;
    }

    @Override
    public Program visitFor(grammarTCLParser.ForContext ctx) {
        Program p = new Program();
        String lCond = newLabel("for_cond");
        String lEnd = newLabel("for_end");
        int zero = emitZero(p);

        p.addInstructions(visit(ctx.instr(0)));

        Program condP = new Program();
        condP.addInstructions(visit(ctx.expr()));
        attachLabel(condP, lCond);
        p.addInstructions(condP);

        p.addInstruction(new CondJump(CondJump.Op.JEQU, lastReg, zero, lEnd));
        p.addInstructions(visit(ctx.instr(2)));
        p.addInstructions(visit(ctx.instr(1)));
        p.addInstruction(new JumpCall(JumpCall.Op.JMP, lCond));

        Program endP = new Program();
        endP.addInstruction(new UALi(UALi.Op.ADD, REG_ZERO, REG_ZERO, 0));
        attachLabel(endP, lEnd);
        p.addInstructions(endP);
        return p;
    }

    @Override
    public Program visitReturn(grammarTCLParser.ReturnContext ctx) {
        Program p = new Program();
        p.addInstructions(visit(ctx.expr()));
        p.addInstruction(new UAL(UAL.Op.OR, REG_RET_VAL, lastReg, REG_ZERO));
        p.addInstruction(new JumpCall(JumpCall.Op.JMP, currentFunctionEndLabel));
        return p;
    }

    // --- Appels & tableaux (hooks a caler avec Wail) ---

    @Override
    public Program visitCall(grammarTCLParser.CallContext ctx) {
        Program p = new Program();
        String fname = ctx.VAR().getText();
        for (grammarTCLParser.ExprContext arg : ctx.expr()) {
            p.addInstructions(visit(arg));
            p.addInstruction(new UALi(UALi.Op.SUB, REG_SP, REG_SP, 1));
            p.addInstruction(new Mem(Mem.Op.ST, REG_SP, lastReg));
        }
        p.addInstruction(new JumpCall(JumpCall.Op.CALL, "fct_" + fname));
        int res = newReg();
        p.addInstruction(new UAL(UAL.Op.OR, res, REG_RET_VAL, REG_ZERO));
        lastReg = res;
        return p;
    }

    @Override
    public Program visitTab_initialization(grammarTCLParser.Tab_initializationContext ctx) {
        throw new UnsupportedOperationException("Tab_initialization a completer avec la convention tas");
    }

    @Override
    public Program visitTab_access(grammarTCLParser.Tab_accessContext ctx) {
        throw new UnsupportedOperationException("Tab_access a completer avec la convention tas");
    }

    private Type parseTypeCtx(grammarTCLParser.TypeContext ctx) {
        if (ctx instanceof grammarTCLParser.Tab_typeContext) {
            return new ArrayType(parseTypeCtx(((grammarTCLParser.Tab_typeContext) ctx).type()));
        }
        String txt = ctx.getText();
        if ("int".equals(txt)) return new PrimitiveType(Type.Base.INT);
        if ("bool".equals(txt)) return new PrimitiveType(Type.Base.BOOL);
        return new UnknownType();
    }
}