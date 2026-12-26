import java.util.HashMap;
import java.util.Map;

import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;

import Type.Type;
import Type.UnknownType;
import Type.PrimitiveType;

public class TyperVisitor extends AbstractParseTreeVisitor<Type> implements grammarTCLVisitor<Type> {

    private Map<UnknownType,Type> types = new HashMap<UnknownType,Type>();

    public Map<UnknownType, Type> getTypes() {
        return types;
    }

    @Override
    public Type visitNegation(grammarTCLParser.NegationContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitNegation'");
    }

    @Override
    public Type visitComparison(grammarTCLParser.ComparisonContext ctx) {
        //la on veut voir si on peut faire une comparaison > , < , >= et <=
        //on doit donc avoir le meme type des int

        Type enfantg = visit(ctx.expr(0));
        Type enfantd = visit(ctx.expr(1));

        PrimitiveType test = new PrimitiveType(Type.Base.INT) ;
        Map<UnknownType, Type> unifyg = enfantg.unify(test);
        Map<UnknownType, Type> unifyd = enfantd.unify(test);
            
        if(unifyd == null || unifyg == null){
            throw new RuntimeException("la comparaison est impossible car les types ne sont pas des entiers");
        }
        else{
            //on sait que on compare deux int, donc on renvoie que on a un bool
            //ce n'est pas ici que on regarde si ce bool est true ou false
            PrimitiveType res = new PrimitiveType(Type.Base.BOOL) ;
            return res;
        }

    }

    @Override
    public Type visitOr(grammarTCLParser.OrContext ctx) {
        //meme choses que AND

        Type enfantg = visit(ctx.expr(0));
        Type enfantd = visit(ctx.expr(1));


        PrimitiveType test = new PrimitiveType(Type.Base.BOOL) ;
        Map<UnknownType, Type> unifyg = enfantg.unify(test);
        Map<UnknownType, Type> unifyd = enfantd.unify(test);
            
        if(unifyd == null || unifyg == null){
            throw new RuntimeException("la comparaison est impossible car les types ne sont pas des booléens ou auto");
        }
        else{
            return test;
        }
    }

    @Override
    public Type visitOpposite(grammarTCLParser.OppositeContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitOpposite'");
    }

    @Override
    public Type visitInteger(grammarTCLParser.IntegerContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitInteger'");
    }

    @Override
    public Type visitTab_access(grammarTCLParser.Tab_accessContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitTab_access'");
    }

    @Override
    public Type visitBrackets(grammarTCLParser.BracketsContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitBrackets'");
    }

    @Override
    public Type visitCall(grammarTCLParser.CallContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitCall'");
    }

    @Override
    public Type visitBoolean(grammarTCLParser.BooleanContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitBoolean'");
    }

    @Override
    public Type visitAnd(grammarTCLParser.AndContext ctx) {
        //le but: trouver le type d'un and entre deux type et savoir si les deux types sont les memes
        //ce type doit etre un booleen ou auto car && ce fait que entre des boolees 

        // on recupere le type des deux enfants de ctx
        Type enfantg = visit(ctx.expr(0));
        Type enfantd = visit(ctx.expr(1));

        //on teste si c'est le meme type

        //on test si les types sont des boolees ou auto
        PrimitiveType test = new PrimitiveType(Type.Base.BOOL) ;
        Map<UnknownType, Type> unifyg = enfantg.unify(test);
        Map<UnknownType, Type> unifyd = enfantd.unify(test);
            
        //si un des deux map n'etait pas unifiable avec bool alors il a renvoyer nul
        if(unifyd == null || unifyg == null){
            throw new RuntimeException("la comparaison est impossible car les types ne sont pas des booléens ou auto");
        }
        else{
            //les deux types sont unfiable avec bool donc on renvoie un bool
            return test;
        }

    }

    @Override
    public Type visitVariable(grammarTCLParser.VariableContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitVariable'");
    }

    @Override
    public Type visitMultiplication(grammarTCLParser.MultiplicationContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitMultiplication'");
    }

    @Override
    public Type visitEquality(grammarTCLParser.EqualityContext ctx) {
        //on veut tester si on peut fiare == et !=
        // possible avec deux int , deux bool , des tab et des auto

        Type enfantg = visit(ctx.expr(0));
        Type enfantd = visit(ctx.expr(1));

        Map<UnknownType, Type> unify_possible = enfantg.unify(enfantd);
            
        if(unify_possible == null){
            // compraison/unification impossible ex un bool et un int
            throw new RuntimeException("la comparaison est impossible car les deux types ne sont pas unifiables");
        }
        else{
            PrimitiveType test = new PrimitiveType(Type.Base.BOOL) ;
            return test;
        }
    }

    @Override
    public Type visitTab_initialization(grammarTCLParser.Tab_initializationContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitTab_initialization'");
    }

    @Override
    public Type visitAddition(grammarTCLParser.AdditionContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitAddition'");
    }

    @Override
    public Type visitBase_type(grammarTCLParser.Base_typeContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitBase_type'");
    }

    @Override
    public Type visitTab_type(grammarTCLParser.Tab_typeContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitTab_type'");
    }

    @Override
    public Type visitDeclaration(grammarTCLParser.DeclarationContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitDeclaration'");
    }

    @Override
    public Type visitPrint(grammarTCLParser.PrintContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitPrint'");
    }

    @Override
    public Type visitAssignment(grammarTCLParser.AssignmentContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitAssignment'");
    }

    @Override
    public Type visitBlock(grammarTCLParser.BlockContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitBlock'");
    }

    @Override
    public Type visitIf(grammarTCLParser.IfContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitIf'");
    }

    @Override
    public Type visitWhile(grammarTCLParser.WhileContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitWhile'");
    }

    @Override
    public Type visitFor(grammarTCLParser.ForContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitFor'");
    }

    @Override
    public Type visitReturn(grammarTCLParser.ReturnContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitReturn'");
    }

    @Override
    public Type visitCore_fct(grammarTCLParser.Core_fctContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitCore_fct'");
    }

    @Override
    public Type visitDecl_fct(grammarTCLParser.Decl_fctContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitDecl_fct'");
    }

    @Override
    public Type visitMain(grammarTCLParser.MainContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitMain'");
    }

    
}
