package Type;
import java.util.Map;
import java.util.HashMap;

public  class PrimitiveType extends Type {
    private Type.Base type; 
    
    /**
     * Constructeur
     * @param type type de base
     */
    public PrimitiveType(Type.Base type) {
        this.type = type;
    }

    /**
     * Getter du type
     * @return type
     */
    public Type.Base getType() {
        return type;
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        if(t instanceof UnknownType){
            return t.unify(this);
        }
        else if(this.equals(t)){
            return new HashMap <>(); //{}
        }
        else{
            return null;
        }
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        return this;
    }

    @Override
    public boolean contains(UnknownType v) {
        return false;
    }

    @Override
    public boolean equals(Object t) {
        if(t instanceof PrimitiveType){
            PrimitiveType x = (PrimitiveType) t;
            if(this.type == x.type){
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
        if(this.type == Type.Base.INT){
            return "int";
        }
        else{
            return "bool";
        }
    }

}



