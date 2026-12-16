package RegisterAllocation;

import Asm.*;
import Graph.OrientedGraph;

import java.util.ArrayList;
import java.util.HashMap;

public class ControlGraph {
    private OrientedGraph<Instruction> ctrlGraph;
    private ArrayList<Instruction> instructions;

    public ControlGraph(Program program) {
        this.ctrlGraph = new OrientedGraph<Instruction>();
        // Récupère la liste retournée par le groupe 2 contenant les instructions du programme
        this.instructions = program.getInstructions();
        build();
    }

    /// Ajoute un sommet à la suite
    private void addEdge(Instruction u, Instruction v){
        if(!ctrlGraph.hasEdge(u, v)){
            ctrlGraph.addEdge(u,v);
        }
    }

    /// Permet de construire le graphe de contrôle
    private void build(){
        // Créé une HashMap des labels dans laquelle on associe chaque label à son instruction
        HashMap<String, Instruction> labelMap = new HashMap<>();
        for(Instruction instruction : instructions){
            ctrlGraph.addVertex(instruction);
            if(instruction.getLabel() != null && !instruction.getLabel().isEmpty()){
                labelMap.put(instruction.getLabel(), instruction);
            }
        }


        for(int i = 0; i < instructions.size(); i++){
            Instruction currentInst = instructions.get(i);
            Instruction nextInst = null;
            if(i+1 < instructions.size()){
                nextInst = instructions.get(i+1);
            }
            // Si c'est une instruction Jump ou Call (sans condition)
            if(currentInst instanceof JumpCall){
                JumpCall jumpCall = (JumpCall) currentInst;
                if(jumpCall.getName().equals("JMP")){
                    // On ne se sert pas de la prochaine instruction (nextInst) et on va directement à l'instruction cible du Jump
                    Instruction targetInst = labelMap.get(jumpCall.getAddress());
                    if (targetInst != null) {
                        addEdge(currentInst, targetInst);
                    }
                }
                // Si c'est un Call, on passe directement à la prochaine instruction (on ne créé pas d'arrête avec la fonction qui est Call)
                else{
                    if(nextInst != null){
                        addEdge(currentInst, nextInst);
                    }
                }
            }
            // Si c'est un Jump avec condition
            else if(currentInst instanceof CondJump){
                CondJump condJump = (CondJump) currentInst;
                // On ajoute l'instruction suivante dans le programme (se trouvant juste après le Jump)
                if(nextInst != null){
                    addEdge(currentInst, nextInst);
                }
                // On ajoute l'instruction se trouvant à la destination cible du Jump
                Instruction targetInst = labelMap.get(condJump.getAddress());
                if (targetInst != null) {
                    addEdge(currentInst, targetInst);
                }
            }
            // Si c'est un Ret ou un Stop
            else if(currentInst instanceof Ret || currentInst instanceof Stop){
                // Fin de la fonction ou du programme, il n'y a aucun suivant
                continue;
            }
            // Si c'est Mem, IO, UAL ou UALi
            else{
                if(nextInst != null ){
                    // On ajoute simplement l'instruction à la suite
                    addEdge(currentInst, nextInst);
                }
            }
        }
    }

    /// Renvoie la liste des instructions (sommets) suivant l'instruction entrée en paramètre (sommets vers lesquels pointent le sommet u)
    public ArrayList<Instruction> getNext(Instruction u) {
        return ctrlGraph.getOutNeighbors(u);
    }

    /// Renvoie la liste des instructions (sommets) précédent l'instruction entrée en paramètre (sommets qui ont un arc qui pointent vers le sommet u)
    public ArrayList<Instruction> getPrevious(Instruction u) {
        return ctrlGraph.getInNeighbors(u);
    }

    /// Renvoie le graphe actuel
    public OrientedGraph<Instruction> getCtrlGraph() {
        return ctrlGraph;
    }
}
