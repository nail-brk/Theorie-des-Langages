import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import javax.management.RuntimeErrorException;

import org.antlr.v4.runtime.tree.AbstractParseTreeVisitor;

import Type.Type;
import Type.UnknownType;
import Type.PrimitiveType;
import Type.ArrayType;
import Type.FunctionType;


public class TyperVisitor extends AbstractParseTreeVisitor<Type> implements grammarTCLVisitor<Type> {

    private Map<UnknownType,Type> types = new HashMap<UnknownType,Type>();
    private Deque <Map<String,UnknownType>> portees = new ArrayDeque<>();
    private Type retourCourant;
    public Map<UnknownType, Type> getTypes() {
        return types;
    }


    private void unifier(Type a,Type b){
        Map<UnknownType,Type> m = a.substituteAll(types).unify(b.substituteAll(types));
        // On applique les substitutions déjà connues à a et b, puis on tente de les unifier ce qui résulte en une map (valeur de retour de unify)
        if (m==null){ // Si unify renvoie null alors les types ne sont pas unifiables
            throw new RuntimeException("Erreur de Typage.");
        }
        // Sinon on met à jour les types des valeurs déjà présentes avec la nouvelle substitution
        types.replaceAll((k,v)-> v.substituteAll(m));
        // On ajoute les nouvelles substitutions 
        types.putAll(m);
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
        //ctx est un noeud avec un tableau et son indice t[i]

        //on recupere 
        Type tableau = visit(ctx.expr(0));
        Type indice = visit(ctx.expr(1));

        //on verifie que indice est un int
        Type testint = new PrimitiveType(Type.Base.INT);
        if(indice.unify(testint) == null){
            //on a bien un t[i] qui est valide
            //on retourne donc le type de l'indice de notre tabmeau
            throw new UnsupportedOperationException("l'acces au tableau est impossible l'indice n'est pas un entier");

        }
        

        //on verifie que tableau est un teableau
        if(tableau instanceof ArrayType){
            //c'est le cas donc on le transforme
            ArrayType tab = (ArrayType) tableau;
                //on retourne donc le type de l'indice de notre tabmeau
                return tab.getTabType();

        }
        else if(tableau instanceof UnknownType){
            //le tableau est de type inconnu donc la case aussi
            return new UnknownType();

        }
        else{
            throw new UnsupportedOperationException("l'acces au tableau est impossible car ce n'est pas un tableau");
        }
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
        // variable dont on doit établir le type
        String nom = ctx.VAR().getText();
        // pile de dictionnaire dans laquelle on stocke les variables en fonction de leur portée.
        // on renvoie le type de la variable en parcourant de la portée la plus locale à la plus globale.
        for (Map<String,UnknownType> portee : portees){
            if (portee.containsKey(nom)){ 
                return portee.get(nom);
            }
        }
        throw new RuntimeException("Variable non déclarée : " +nom);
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
        //on veut trouver le types d'un noeud qui est un tab

        //on regarde combien on a de elements dans notres tableau
        if(ctx.expr().size() == 0){
            // si on a pas d'element alors on a une liste vide, donc un liste d'element qui ne sont pas encore connus
            ArrayType test = new ArrayType(new UnknownType()) ;
            return test;

        }
        else{
            //on sait que on a des elements on regarde le premier et on voit si ils sont tous du meme types

            Type enfant1 = visit(ctx.expr(0));
            for(int i=1 ; i<ctx.expr().size() ; i++){
                //on regarde si chaque elt de la liste est le meme que le premier

                Map<UnknownType, Type> unify_possible = enfant1.unify(visit(ctx.expr(i)));
                if(unify_possible == null){
                    // compraison/unification impossible ex un bool et un int
                    throw new RuntimeException("Tout les elements de la liste ne sont pas les memes/unifiables");
                }

            }
            //on renvoie le tableau avec le type du premier elt car si on est arriver ici tout les eltms sont du meme types que le premiers
            return new ArrayType(enfant1);

        }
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
         // Traite une déclaration : "type nom;" ou "type nom = valeur;"
        String nom = ctx.VAR().getText();
        //on regarde dans la portée courante si la variable est déclarée
        if (portees.peek().containsKey(nom)){
            throw new RuntimeException("Variable déjà déclarée.");
        }
        // on déclare une variable de type inconnue qui représente la variable nom
        UnknownType ut_v = new UnknownType(ctx.VAR());
        // la variable a le type écrit (si c'est auto, il faut le déduire)
        unifier(ut_v, visit(ctx.type()));
        // s'il y a une valeur, son type doit être compatible avec la variable
        if (ctx.expr()!= null){
            unifier(ut_v, visit(ctx.expr()));
        }
        // on enregistre la variable dans la portée courante
        portees.peek().put(nom,ut_v);
        return null;
    }

    @Override
    public Type visitPrint(grammarTCLParser.PrintContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitPrint'");
    }

    // Cherche une variable de la plus locale à la plus globale
    private UnknownType chercher(String nom){
        for(Map<String,UnknownType>portee : portees){
            if (portee.containsKey(nom)){
                return portee.get(nom);
            }
        }
        throw new RuntimeException("Variable non déclarée");
    }

    @Override
    public Type visitAssignment(grammarTCLParser.AssignmentContext ctx) {
        // type de la variable à gauche
        Type cible = chercher(ctx.VAR().getText());

        // toutes les expr sauf la dernière sont des indices
        int dernier= ctx.expr().size()-1;
        for(int i=0;i<dernier;i++){
            //un indice doit être un INT
            unifier(visit(ctx.expr(i)), new PrimitiveType(Type.Base.INT));

            // cible doit être un tableau
            Type elt=new UnknownType();
            unifier(cible, new ArrayType(elt));
            cible = elt;
        }
        unifier(cible, visit(ctx.expr(dernier)));
        return null;
    }

    @Override
    public Type visitBlock(grammarTCLParser.BlockContext ctx) {
        // On crée une portée pour le block
        portees.push(new HashMap<>());
        // pour chaque instruction dans le block
        for (grammarTCLParser.InstrContext instruction : ctx.instr()){
            //on verifie les types de l'instruction dans l'ordre du programme
            visit(instruction); 
        }
        //on a fini de traiter le block donc on peut retirer la portée
        portees.pop();
        return null;
    }

    @Override
    public Type visitIf(grammarTCLParser.IfContext ctx) {
        //on regarde si le if est valide
        // on a ctx.expr() condition , instr(0) l'instruction du if et instr(1) le else

        //on verifie si la condition du if est bonne (un bool)
        Type condition = visit(ctx.expr());
        PrimitiveType test = new PrimitiveType(Type.Base.BOOL) ;
        Map<UnknownType, Type> unifyif = condition.unify(test);

        if(unifyif == null){
            throw new RuntimeException("La conditions du if n'est pas un bool/ n'est pas unifiable avec un bool");
        }

        //si la condition du if est bon on verifie l'instruction du if
        visit(ctx.instr(0));

        //on test la meme chose pour le else mais on regarde deja si il y'en a un
        if(ctx.instr().size() > 1){
            visit(ctx.instr(1));
        }

        return null;
    }

    @Override
    public Type visitWhile(grammarTCLParser.WhileContext ctx) {
        //on verifie si la condition du while est bonne (un bool)
        Type condition = visit(ctx.expr());
        PrimitiveType test = new PrimitiveType(Type.Base.BOOL) ;
        Map<UnknownType, Type> unifyif = condition.unify(test);

        if(unifyif == null){
            throw new RuntimeException("La conditions du while n'est pas un bool");
        }

        //puis on visite l'instruction de la boucle
        visit(ctx.instr());

        return null;
    }

    @Override
    public Type visitFor(grammarTCLParser.ForContext ctx) {
        // On crée la portee d'une FOR
        portees.push(new HashMap<>());
        //Initialisation
        visit(ctx.instr(0));
        // On vérifie si la condition est bien un booléen
        unifier(visit(ctx.expr()),new PrimitiveType(Type.Base.BOOL));
        // On vérifie l'incrément
        visit(ctx.instr(1));
        // On vérifie le corps du FOR
        visit(ctx.instr(2));
        // On quitte le FOR
        portees.pop();
        return null;
    }

    @Override
    public Type visitReturn(grammarTCLParser.ReturnContext ctx) {
        // Le type retourné doit être compatible avec le type annoncé
        unifier(visit(ctx.expr()), retourCourant);
        return null;
        
    }

    @Override
    public Type visitCore_fct(grammarTCLParser.Core_fctContext ctx) {
        // Pour chaque instruction 
        for (grammarTCLParser.InstrContext instruction : ctx.instr()){
            // on vérifie le type de l'instruction
            visit(instruction);
        }
        // Type de l'expression réellement retournée
        Type retour = visit(ctx.expr());
        //  il doit être compatible avec le type annoncé par la fonction        
        unifier(retour, retourCourant);
        return null;
    }

    @Override
    public Type visitDecl_fct(grammarTCLParser.Decl_fctContext ctx) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'visitDecl_fct'");
    }

    @Override
    public Type visitMain(grammarTCLParser.MainContext ctx) {
        // on vérifie les types de chacune des fonctions, dans l'ordre du programme
        for(grammarTCLParser.Decl_fctContext fonction : ctx.decl_fct()){
            visit(fonction);
        }
        // Le type de retour attendu par le main est un type INT
        retourCourant = new PrimitiveType(Type.Base.INT);
        // nouvelle portée pour les variables du main
        portees.push(new HashMap<>());
        //on verifie les types dans le main
        visit(ctx.core_fct());
        // on quitte le main donc on retire la portée
        portees.pop();
        return null;
    }

    
}
