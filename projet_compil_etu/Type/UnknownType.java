package Type;
import java.util.Map;
import java.util.HashMap;


import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;

public class UnknownType extends Type {
    private String varName;
    private int varIndex;
    private static int newVariableCounter = 0;

    /**
     * Constructeur sans nom
     */
    public UnknownType(){
        this.varIndex = newVariableCounter++;
        this.varName = "#";
    }

    /**
     * Constructeur à partir d'un nom de variable et un numéro
     * @param s nom de variable
     * @param n numéro de la variable
     */
    public UnknownType(String s, int n)  {
        this.varName = s;        
        this.varIndex = n;
    }

    /**
     * Constructeur à partir d'un ParseTree (standardisation du nom de variable)
     * @param ctx ParseTree
     */
    public UnknownType(ParseTree ctx) {
        this.varName = ctx.getText();
        if (ctx instanceof TerminalNode) {
            this.varIndex = ((TerminalNode)ctx).getSymbol().getStartIndex();
        } else {
            if (ctx instanceof ParserRuleContext) {
                this.varIndex = ((ParserRuleContext)ctx).getStart().getStartIndex();
            }
            else {
                throw new Error("Illegal UnknownType construction");
            }
        }
    }

    /**
     * Getter du nom de variable de type
     * @return variable de type
     */
    public String getVarName() {
        return varName;
    }

    /**
     * Getter du numéro de variable de type
     * @return numéro de variable de type
     */
    public int getVarIndex() {
        return varIndex;
    }

    /**
     * Setter du numéro de variable de type
     * @param n numéro de variable de type
     */
    public void setVarIndex(int n) {
        this.varIndex = n;
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        Map<UnknownType, Type> res = new HashMap <>(); //{}
        if(t instanceof PrimitiveType){
            res.put(this,t); //{this = t}
            return res;
        }
        else if(t instanceof ArrayType){
            // si A unify avec A[], on renvoie null car A[] contient A
            // si A unify avec function int -> A on renvoie null
            if(t.contains(this)){
                return null;
            }
            else{
                res.put(this,t); //{this = t}
                return res;
            }
        }
        else if(t instanceof UnknownType){
            if(this.equals(t)){
                return res; //{}
            }
            else{
                res.put(this,t); //{this = t}
                return res;
            }
        }
        else if (t instanceof FunctionType){
            if(t.contains(this)){
                return null;
            }
            else{
                res.put(this,t); //{this = t}
                return res;
            }
        }
        else{
            return null;
        }
        
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        if(this.contains(v)){
            return t;
        }
        else{
            return this;
        }
    }

    @Override
    public boolean contains(UnknownType v) {
        // ou if(this.equals(v)) mais plus clair pour nous de tout ecrire
        if(this.varName.equals(v.varName) && this.varIndex == v.varIndex){
            return true;
        }
        else{
            return false;
        }
    }

    @Override
    public boolean equals(Object t) {
        if(t instanceof UnknownType){
            UnknownType x = (UnknownType) t;
            //appel le equals de la classe String que on a pas a faire, == compare en memoire 
            //donc deux string ecrits pareils sont dans des mem diff  
            if(this.varName.equals(x.varName) && this.varIndex == x.varIndex){
                return true;
            }
            else{
                return false;
            }
        }
        else{
            return false;
        }
    }

    @Override
    public String toString() {
        return "nom: " + this.varName + ", Index: " + this.varIndex ;
    }

    

}
