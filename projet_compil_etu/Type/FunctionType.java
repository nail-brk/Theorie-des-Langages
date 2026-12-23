package Type;
import java.util.ArrayList;
import java.util.Map;

public class FunctionType extends Type {
    private Type returnType;
    private ArrayList<Type> argsTypes;
    
    /**
     * Constructeur
     * @param returnType type de retour
     * @param argsTypes liste des types des arguments
     */
    public FunctionType(Type returnType, ArrayList<Type> argsTypes) {
        this.returnType = returnType;
        this.argsTypes = argsTypes;
    }

    /**
     * Getter du type de retour
     * @return type de retour
     */
    public Type getReturnType() {
        return returnType;
    }

    /**
     * Getter du type du i-eme argument
     * @param i entier
     * @return type du i-eme argument
     */
    public Type getArgsType(int i) {
        return argsTypes.get(i);
    }

    /**
     * Getter du nombre d'arguments
     * @return nombre d'arguments
     */
    public int getNbArgs() {
        return argsTypes.size();
    }

    @Override
    public Map<UnknownType, Type> unify(Type t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'unify'");
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        ArrayList<Type> nvliste = new ArrayList<>();
        // je test si v est contenu dans toute ma fonction
        if(this.contains(v) == false){
            return this;
        }
        // v est contenu dans ma focntion
        Type nvreturn = getReturnType().substitute(v,t);
        for(int i= 0 ; i< this.getNbArgs() ; i++){
            nvliste.add(getArgsType(i).substitute(v,t));
        }

        FunctionType nvfunction = new FunctionType(nvreturn , nvliste);
        return nvfunction;
    }

    @Override
    public boolean contains(UnknownType v) {
        // le but voir quand une fonctions contient v , dans les parametre ou dans le resultat
        //une boucle qui parcourt tout les args de la focntion
        for(int i= 0 ; i< this.getNbArgs() ; i++){
            // si l'arg contient v
            if(getArgsType(i).contains(v)){
                return true;
            }

        }
        //on a test tout les elements sauf celui de la fin le retour
        if(getReturnType().contains(v)){
            return true;
        }
        return false;
        
    }

    @Override
    public boolean equals(Object t) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'equals'");
    }

    @Override
    public String toString() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'toString'");
    }

}
