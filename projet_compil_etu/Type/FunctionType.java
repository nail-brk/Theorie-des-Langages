package Type;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;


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

                for(int i= 0; i< this.getNbArgs() ; i++){
                    //on teste pour chaque argument

                    //on detail le type gauche et droite en regardant dans la liste de res , si les inconnu ne sont pas deja definit par un type
                    //cela permet de gere le cas ou dans res on a deja A = int , si apres on a A unify de bool 
                    //le subAll deja codé va dire que A = int et gauche va devenir int au lieu de rester A

                    Type gauche = this.getArgsType(i).substituteAll(res);
                    Type droite = fct.getArgsType(i).substituteAll(res);

                    // on cree du coup u nv map qui permet de voir si on est capable de unifier les deux cotés
                    Map<UnknownType, Type> partielle = gauche.unify(droite);

                    if(partielle == null){
                        // une paire n'est pas unifiable, donc les fonctions ne le sont pas
                        return null;
                    }
                    // si on peut les unifier en ayant en plus verifier que il n'etait pas deja definit auparavant
                    res.putAll(partielle);
                }
                
                //on test ensuite le type de retour
                if(this.returnType.unify(fct.returnType) != null){
                    //on test le type de retour si il est pas null, donc si il est unifiable

                    //puis on fait la meme chose que precedement , pour voir si on a la possibilité de unifier ou pas
                    //cela nous permet de verifier si le type de retour n a pas deja etait definit
                    Type gauche = this.getReturnType().substituteAll(res);
                    Type droite = fct.getReturnType().substituteAll(res);

                    Map<UnknownType, Type> partielle = gauche.unify(droite);

                    if(partielle == null){
                        return null;
                    }
                    res.putAll(partielle);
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
            if(this.getArgsType(i).contains(v)){
                return true;
            }

        }
        //on a test tout les elements sauf celui de la fin le retour
        if(this.getReturnType().contains(v)){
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
