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
        Map<UnknownType, Type> res = new HashMap <>(); //{}
        if(t instanceof UnknownType){
            // ce cas est deje gerer dans la classe unkown
            return t.unify(this);
        }
        else if(t instanceof PrimitiveType || t instanceof ArrayType ){
            // si t est int bool ou tab impossible de unifier avec une fonction
            return null;
        }
        else {
            //on a donc t une fonction donc on transforme pour utiliser les methodes dessus
            FunctionType fct = (FunctionType) t;
            if(this.getNbArgs() == fct.getNbArgs()){                
                //on regarde le unify des retour
                if(this.returnType.unify(fct.returnType) != null){
                    //on rajoute le type de retour si il est pas null, donc si il est unifiable
                    res.putAll(this.returnType.unify(fct.returnType));

                    for(int i= 0; i< this.getNbArgs() ; i++){
                        //on teste pour chaque
                        if(this.getArgsType(i).unify(fct.getArgsType(i)) != null){

                            res.putAll(this.getArgsType(i).unify(fct.getArgsType(i)));
                        }
                        else{
                            //a partir de un cas qui n'est pas unifable on a null
                            return null;
                        }
                    }
                }
                else{
                    return null;
                }
                

            }
            else{
                // pas le meme nb d'arguments
                return null;
            }
        }
        return res;
    }

    @Override
    public Type substitute(UnknownType v, Type t) {
        // je test si v est contenu dans toute ma fonction
        if(this.contains(v) == false){
            return this;
        }
        ArrayList<Type> nvliste = new ArrayList<>();
        // v est contenu dans ma focntion
        Type nvreturn = this.getReturnType().substitute(v,t);
        for(int i= 0 ; i< this.getNbArgs() ; i++){
            //on ajoute dans la liste , le resultat de chaque arguments qui a etait change ou pas changé avec substitute
            nvliste.add(this.getArgsType(i).substitute(v,t));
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
        if(t instanceof FunctionType){
            FunctionType test = (FunctionType) t;
            // je transforme t en function puis je test l'egalité du nb d'argmunents 
            //si il ne sont pas egaux je sais que les functions ne sont pas égales
            if(this.getNbArgs() == test.getNbArgs()){
                //si y'a le meme nb d'arg je test l'egalité des test retours
                if(this.getReturnType().equals( test.getReturnType())){
                    //si c'est la cas on test tout les arguments
                    int i=0;
                    while(i<this.getNbArgs() && this.getArgsType(i).equals(test.getArgsType(i))){
                        i=i+1;
                    }
                    return (i==this.getNbArgs( ));
                }
                else{
                    return false;
                }
            }
            else{
                return false;
            }
            
        }
        else {
            return false;
        }
    }

    @Override
    public String toString() {
        String s = "";
        s = s + "(";
        //on ajoute tout les arguments
        for(int i = 0; i<this.getNbArgs() ; i++){
            if(i==0 ){
                s = s + this.getArgsType(i) ;
            }
            else{
                s = s + ", " + this.getArgsType(i) ;
            }
        }
        s = s + ") -> ";

        s = s + this.getReturnType();
        return s;
    }

}
