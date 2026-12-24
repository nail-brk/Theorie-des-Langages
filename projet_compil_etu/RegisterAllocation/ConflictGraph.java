package RegisterAllocation;

import Asm.*;
import Asm.IO;
import Graph.UnorientedGraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

public class ConflictGraph{
    private UnorientedGraph<Integer> cfltGraph;

    public ConflictGraph(Program program){
        //On recupere le graph de controle et les LVentry/exit
        ControlGraph ctrlGraph = new ControlGraph(program);
        LV lv = new LV(program, ctrlGraph);
        //On initie cfltGraph comme un graph vide
        cfltGraph = new UnorientedGraph<>();
        ArrayList<Instruction> instructions = program.getInstructions();

        //On rajoute tout nos registres virtuels comme sommet de notre graph
        for (int i = 0; i < instructions.size(); i++) {
           Instruction instruction = instructions.get(i);
            //Rajouter un sommet Ri a notre graphe
            if (instruction instanceof UAL){
            UAL ual = (UAL) instruction;
            cfltGraph.addVertex(ual.getSr1());
            cfltGraph.addVertex(ual.getSr2());
            cfltGraph.addVertex(ual.getDest());
            }
            else if (instruction instanceof UALi){
                UALi uali = (UALi) instruction;
                cfltGraph.addVertex(uali.getSr());
                cfltGraph.addVertex(uali.getDest());
            }
            else if (instruction instanceof Mem) {
                Mem mem = (Mem) instruction;
                cfltGraph.addVertex(mem.getAddress());
                cfltGraph.addVertex(mem.getDest());
            }
            else if (instruction instanceof CondJump){
                CondJump condJump = (CondJump) instruction;
                cfltGraph.addVertex(condJump.getSr1());
                cfltGraph.addVertex(condJump.getSr2());
            } else if (instruction instanceof IO) {
                IO io = (IO) instruction;
                cfltGraph.addVertex(io.getReg());
            }
        }
        

        HashMap<Instruction, Set<Integer>> killMap = lv.getKillMap();
        HashMap<Instruction, Set<Integer>> lvExits = lv.getLvExits();
        HashMap<Instruction, Set<Integer>> lvEntry = lv.getLvEntry();
        for(Instruction instruction : instructions){
            //On relie par une arête chaque registre défini (kill) à tous les registres vivants en sortie (lvExits) qui sont différents de lui
            for(int Rt : killMap.get(instruction)){
                for(int Rj : lvExits.get(instruction)){
                    if(Rt != Rj){cfltGraph.addEdge(Rt, Rj);}   
                }
            }

            //One relie egalement les paires de registres distincts présents en même temps dans lvEntry
            List<Integer> registres = new ArrayList<>(lvEntry.get(instruction));
            for (int i = 0; i < registres.size(); i++) {
                for (int j = i + 1; j < registres.size(); j++) {
                    cfltGraph.addEdge(registres.get(i), registres.get(j));
                }
            }
        }

        //On colore le graph en utilisant la methode fournit
        cfltGraph.color(); 
    }

    /**
    * Getter de la couleur d'un registre dans le graphe de conflit
    * @param virtualReg Registre virtuel
    * @return int couleur
    */
    public int getColor(int virtualReg) {
        return cfltGraph.getColor(virtualReg);
    }
    

}