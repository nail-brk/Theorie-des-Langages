package Type;
import java.util.Map;

public class ArrayType extends Type{
    private Type tabType;
    
    /**
     * Constructeur
     * @param t type des éléments du tableau
     */
    public ArrayType(Type t) {
        this.tabType = t;
    }

    /**
     * Getter du type des éléments du tableau
     * @return type des éléments du tableau
     */
    public Type getTabType() {
       return tabType;
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'unify'");
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        return new ArrayType (this.tabType.substitute(v, t));
    }

    @Override
    
    public boolean contains(UnknownType v) {
        return this.tabType.contains(v);
    }

    @Override
    public boolean equals(Object t) {
        if ( t instanceof ArrayType){
            ArrayType x = (ArrayType) t;
            if (x.tabType.equals(this.tabType)){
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
        return this.tabType.toString() + "[]";
    }
}
 
int[].substitue(A, bool)
