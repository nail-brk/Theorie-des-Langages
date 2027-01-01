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

        prog.addInstruction(new UALi(UALi.Op.ADD, REG_ZERO, REG_ZERO, 0));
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

        // Reception des parametres sur la pile (arg[k-1] au sommet SP+0, arg[0] en SP+k-1)
        int k = params.size();
        for (int i = 0; i < k; i++) {
            int pReg = newReg();
            varScopes.peek().put(params.get(i), pReg);
            typeScopes.peek().put(params.get(i), paramTypes.get(i));

            int offset = k - 1 - i;
            if (offset == 0) {
                body.addInstruction(new Mem(Mem.Op.LD, pReg, REG_SP));
            } else {
                int addrReg = newReg();
                body.addInstruction(new UALi(UALi.Op.ADD, addrReg, REG_SP, offset));
                body.addInstruction(new Mem(Mem.Op.LD, pReg, addrReg));
            }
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

  private Program emitBinaryUAL(
        UAL.Op op,
        grammarTCLParser.ExprContext lhs,
        grammarTCLParser.ExprContext rhs) {

    Program p = new Program();

    // Calcul de la partie gauche
    p.addInstructions(visit(lhs));
    int rLeft = lastReg;

    // Sauvegarde de la partie gauche
    p.addInstruction(new UALi(UALi.Op.SUB, REG_SP, REG_SP, 1));
    p.addInstruction(new Mem(Mem.Op.ST, rLeft, REG_SP));

    // Calcul de la partie droite
    p.addInstructions(visit(rhs));
    int rRight = lastReg;

    // Récupération de la partie gauche
    int rLeftSaved = newReg();
    p.addInstruction(new Mem(Mem.Op.LD, rLeftSaved, REG_SP));
    p.addInstruction(new UALi(UALi.Op.ADD, REG_SP, REG_SP, 1));

    int dest = newReg();

    if (op != UAL.Op.MOD) {
        p.addInstruction(new UAL(op, dest, rLeftSaved, rRight));
        lastReg = dest;
        return p;
    }

    // Calcul du modulo
    p.addInstruction(new UAL(UAL.Op.MOD, dest, rLeftSaved, rRight));

    // Si le dividende est positif ou nul, garder le résultat
    String lEnd = newLabel("mod_end");
    p.addInstruction(new UALi(UALi.Op.ADD, REG_ZERO, REG_ZERO, 0));
    p.addInstruction(new CondJump(
        CondJump.Op.JIEQ, REG_ZERO, rLeftSaved, lEnd
    ));

    // Si le reste est nul, garder zéro
    p.addInstruction(new CondJump(
        CondJump.Op.JEQU, dest, REG_ZERO, lEnd
    ));

    // Calculer |diviseur|
    int absDivisor = newReg();
    String lPositive = newLabel("mod_div_positive");
    String lAbsEnd = newLabel("mod_abs_end");

    p.addInstruction(new CondJump(
        CondJump.Op.JINF, rRight, REG_ZERO, lPositive
    ));
    p.addInstruction(new UAL(UAL.Op.SUB, absDivisor, rRight, REG_ZERO));
    p.addInstruction(new JumpCall(JumpCall.Op.JMP, lAbsEnd));

    Program positive = new Program();
    positive.addInstruction(new UAL(UAL.Op.OR, absDivisor, rRight, REG_ZERO));
    attachLabel(positive, lPositive);
    p.addInstructions(positive);

    Program absEnd = new Program();
    attachLabel(absEnd, lAbsEnd);
    p.addInstructions(absEnd);

    // Correction du reste
    p.addInstruction(new UAL(UAL.Op.SUB, dest, dest, absDivisor));

    Program end = new Program();
    attachLabel(end, lEnd);
    p.addInstructions(end);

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
        if (exprs.size() == 1) {
            p.addInstructions(visit(exprs.get(0)));
            p.addInstruction(new UAL(UAL.Op.OR, reg, lastReg, REG_ZERO));
            return p;
        }
        if (exprs.size() > 2) {
            throw new UnsupportedOperationException("Affectation multi-dimensionnelle non encore supportee");
        }

        // t[idx] = rhs avec agrandissement dynamique si idx >= len
        p.addInstructions(visit(exprs.get(1))); // rhs
        int valReg = newReg();
        p.addInstruction(new UAL(UAL.Op.OR, valReg, lastReg, REG_ZERO));

        p.addInstructions(visit(exprs.get(0))); // idx
        int idxReg = newReg();
        p.addInstruction(new UAL(UAL.Op.OR, idxReg, lastReg, REG_ZERO));

        int baseReg = reg;
        int oldLenReg = newReg();
        p.addInstruction(new Mem(Mem.Op.LD, oldLenReg, baseReg));

        String lWrite = newLabel("tab_write");
        String lEnd = newLabel("tab_assign_end");

        p.addInstruction(new CondJump(CondJump.Op.JINF, idxReg, oldLenReg, lWrite));

        Program growP = new Program();
        int newBaseReg = newReg();
        growP.addInstruction(new UAL(UAL.Op.OR, newBaseReg, heapReg, REG_ZERO));

        int newLenReg = newReg();
        growP.addInstruction(new UALi(UALi.Op.ADD, newLenReg, idxReg, 1));
        growP.addInstruction(new Mem(Mem.Op.ST, newLenReg, newBaseReg));

        int iReg = newReg();
        growP.addInstruction(new UALi(UALi.Op.ADD, iReg, REG_ZERO, 0));

        String lCopyCond = newLabel("tab_copy_cond");
        String lCopyEnd = newLabel("tab_copy_end");

        Program copyCondP = new Program();
        attachLabel(copyCondP, lCopyCond);
        copyCondP.addInstruction(new CondJump(CondJump.Op.JIEQ, oldLenReg, iReg, lCopyEnd));
        growP.addInstructions(copyCondP);

        int srcAddr = newReg();
        int dstAddr = newReg();
        int tmpVal = newReg();
        growP.addInstruction(new UAL(UAL.Op.ADD, srcAddr, baseReg, iReg));
        growP.addInstruction(new UALi(UALi.Op.ADD, srcAddr, srcAddr, 1));
        growP.addInstruction(new Mem(Mem.Op.LD, tmpVal, srcAddr));

        growP.addInstruction(new UAL(UAL.Op.ADD, dstAddr, newBaseReg, iReg));
        growP.addInstruction(new UALi(UALi.Op.ADD, dstAddr, dstAddr, 1));
        growP.addInstruction(new Mem(Mem.Op.ST, tmpVal, dstAddr));

        growP.addInstruction(new UALi(UALi.Op.ADD, iReg, iReg, 1));
        growP.addInstruction(new JumpCall(JumpCall.Op.JMP, lCopyCond));

        Program copyEndP = new Program();
        attachLabel(copyEndP, lCopyEnd);

        // Initialiser les cases intermédiaires à 0
        int zeroReg = newReg();
        copyEndP.addInstruction(new UALi(UALi.Op.ADD, zeroReg, REG_ZERO, 0));

        int zeroIndex = newReg();
        copyEndP.addInstruction(new UAL(UAL.Op.OR, zeroIndex, oldLenReg, REG_ZERO));

        String lZeroCond = newLabel("tab_zero_cond");
        String lZeroEnd = newLabel("tab_zero_end");

        Program zeroCondP = new Program();
        attachLabel(zeroCondP, lZeroCond);
        zeroCondP.addInstruction(new CondJump(CondJump.Op.JSEQ, zeroIndex, idxReg, lZeroEnd));
        copyEndP.addInstructions(zeroCondP);

        int zeroAddr = newReg();
        copyEndP.addInstruction(new UAL(UAL.Op.ADD, zeroAddr, newBaseReg, zeroIndex));
        copyEndP.addInstruction(new UALi(UALi.Op.ADD, zeroAddr, zeroAddr, 1));
        copyEndP.addInstruction(new Mem(Mem.Op.ST, zeroReg, zeroAddr));

        copyEndP.addInstruction(new UALi(UALi.Op.ADD, zeroIndex, zeroIndex, 1));
        copyEndP.addInstruction(new JumpCall(JumpCall.Op.JMP, lZeroCond));

        Program zeroEndP = new Program();
        zeroEndP.addInstruction(new UALi(UALi.Op.ADD, REG_ZERO, REG_ZERO, 0));
        attachLabel(zeroEndP, lZeroEnd);
        copyEndP.addInstructions(zeroEndP);


        int nextHeap = newReg();
        copyEndP.addInstruction(new UAL(UAL.Op.ADD, nextHeap, newBaseReg, newLenReg));
        copyEndP.addInstruction(new UALi(UALi.Op.ADD, nextHeap, nextHeap, 1));
        copyEndP.addInstruction(new UAL(UAL.Op.OR, heapReg, nextHeap, REG_ZERO));
        copyEndP.addInstruction(new UAL(UAL.Op.OR, reg, newBaseReg, REG_ZERO));

        growP.addInstructions(copyEndP);

        p.addInstructions(growP);

        Program writeP = new Program();
        int targetBase = newReg();
        writeP.addInstruction(new UAL(UAL.Op.OR, targetBase, reg, REG_ZERO));
        int addrReg = newReg();
        writeP.addInstruction(new UAL(UAL.Op.ADD, addrReg, targetBase, idxReg));
        writeP.addInstruction(new UALi(UALi.Op.ADD, addrReg, addrReg, 1));
        writeP.addInstruction(new Mem(Mem.Op.ST, valReg, addrReg));
        writeP.addInstruction(new JumpCall(JumpCall.Op.JMP, lEnd));
        attachLabel(writeP, lWrite);
        p.addInstructions(writeP);

        Program endP = new Program();
        endP.addInstruction(new UALi(UALi.Op.ADD, REG_ZERO, REG_ZERO, 0));
        attachLabel(endP, lEnd);
        p.addInstructions(endP);
        return p;
    }

   @Override
public Program visitPrint(grammarTCLParser.PrintContext ctx) {
    Program p = new Program();

    String name = ctx.VAR().getText();
    Integer reg = lookupVarReg(name);

    if (reg == null) {
        throw new IllegalStateException("Variable non declaree : " + name);
    }

    Type t = lookupVarType(name);

    if (t instanceof ArrayType) {
        emitPrintArray(p, reg, (ArrayType) t);
    } else {
        p.addInstruction(new Asm.IO(Asm.IO.Op.PRINT, reg));
    }

    return p;
}

private void emitPrintArray(Program p, int baseReg, ArrayType arrayType) {

    int lenReg = newReg();
    p.addInstruction(new Mem(Mem.Op.LD, lenReg, baseReg));

    int iReg = newReg();
    p.addInstruction(new UALi(UALi.Op.ADD, iReg, REG_ZERO, 0));

    int charReg = newReg();
    p.addInstruction(new UALi(UALi.Op.ADD, charReg, REG_ZERO, 91));
    p.addInstruction(new Asm.IO(Asm.IO.Op.OUT, charReg));

    String lCond = newLabel("print_tab_cond");
    String lEnd = newLabel("print_tab_end");
    String lNoComma = newLabel("print_tab_no_comma");

    Program condP = new Program();
    attachLabel(condP, lCond);
    condP.addInstruction(
        new CondJump(CondJump.Op.JIEQ, lenReg, iReg, lEnd)
    );
    p.addInstructions(condP);

    p.addInstruction(
        new CondJump(CondJump.Op.JIEQ, iReg, REG_ZERO, lNoComma)
    );

    int commaReg = newReg();
    p.addInstruction(new UALi(UALi.Op.ADD, commaReg, REG_ZERO, 44));
    p.addInstruction(new Asm.IO(Asm.IO.Op.OUT, commaReg));

    int spaceReg = newReg();
    p.addInstruction(new UALi(UALi.Op.ADD, spaceReg, REG_ZERO, 32));
    p.addInstruction(new Asm.IO(Asm.IO.Op.OUT, spaceReg));

    Program noCommaP = new Program();
    attachLabel(noCommaP, lNoComma);
    p.addInstructions(noCommaP);

    int addrReg = newReg();
    p.addInstruction(new UAL(UAL.Op.ADD, addrReg, baseReg, iReg));
    p.addInstruction(new UALi(UALi.Op.ADD, addrReg, addrReg, 1));

    int elemReg = newReg();
    p.addInstruction(new Mem(Mem.Op.LD, elemReg, addrReg));

    // Si les éléments sont des tableaux, afficher récursivement.
    Type elemType = arrayType.getTabType();

    if (elemType instanceof ArrayType) {
        emitPrintArray(p, elemReg, (ArrayType) elemType);
    } else {
        p.addInstruction(new Asm.IO(Asm.IO.Op.PRINT, elemReg));
    }

    p.addInstruction(new UALi(UALi.Op.ADD, iReg, iReg, 1));
    p.addInstruction(new JumpCall(JumpCall.Op.JMP, lCond));

    Program endP = new Program();
    attachLabel(endP, lEnd);

    int closeReg = newReg();
    endP.addInstruction(new UALi(UALi.Op.ADD, closeReg, REG_ZERO, 93));
    endP.addInstruction(new Asm.IO(Asm.IO.Op.OUT, closeReg));

    p.addInstructions(endP);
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
        List<grammarTCLParser.ExprContext> args = ctx.expr();
        for (grammarTCLParser.ExprContext arg : args) {
            p.addInstructions(visit(arg));
            p.addInstruction(new UALi(UALi.Op.SUB, REG_SP, REG_SP, 1));
            p.addInstruction(new Mem(Mem.Op.ST, lastReg, REG_SP));
        }
        JumpCall call = new JumpCall(JumpCall.Op.CALL, "fct_" + fname);
        call.setNbArgs(args.size());
        p.addInstruction(call);
        int res = newReg();
        p.addInstruction(new UAL(UAL.Op.OR, res, REG_RET_VAL, REG_ZERO));
        if (!args.isEmpty()) {
            p.addInstruction(new UALi(UALi.Op.ADD, REG_SP, REG_SP, args.size()));
        }
        lastReg = res;
        return p;
    }

    @Override
public Program visitTab_initialization(grammarTCLParser.Tab_initializationContext ctx) {
    Program p = new Program();
    int n = ctx.expr().size();

    int baseReg = newReg();
    p.addInstruction(new UAL(UAL.Op.OR, baseReg, heapReg, REG_ZERO));

    // Stockage de la taille
    int lenReg = newReg();
    p.addInstruction(new UALi(UALi.Op.ADD, lenReg, REG_ZERO, n));
    p.addInstruction(new Mem(Mem.Op.ST, lenReg, baseReg));

    // Réserver toute la place du tableau avant de créer ses éléments
    p.addInstruction(new UALi(UALi.Op.ADD, heapReg, heapReg, n + 1));

    int ptrReg = newReg();
    p.addInstruction(new UAL(UAL.Op.OR, ptrReg, baseReg, REG_ZERO));

    for (int i = 0; i < n; i++) {
        p.addInstructions(visit(ctx.expr(i)));
        int valReg = lastReg;

        p.addInstruction(new UALi(UALi.Op.ADD, ptrReg, ptrReg, 1));
        p.addInstruction(new Mem(Mem.Op.ST, valReg, ptrReg));
    }

    lastReg = baseReg;
    return p;
}

    @Override
    public Program visitTab_access(grammarTCLParser.Tab_accessContext ctx) {
        Program p = new Program();
        p.addInstructions(visit(ctx.expr(0)));
        int baseReg = lastReg;

        p.addInstructions(visit(ctx.expr(1)));
        int idxReg = lastReg;

        int addrReg = newReg();
        p.addInstruction(new UAL(UAL.Op.ADD, addrReg, baseReg, idxReg));
        p.addInstruction(new UALi(UALi.Op.ADD, addrReg, addrReg, 1));

        int valReg = newReg();
        p.addInstruction(new Mem(Mem.Op.LD, valReg, addrReg));
        lastReg = valReg;
        return p;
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