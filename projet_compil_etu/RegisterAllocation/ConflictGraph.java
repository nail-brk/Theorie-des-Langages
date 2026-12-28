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
    private LV lv;

    public ConflictGraph(Program program){
        //On recupere le graph de controle et les LVentry/exit
        ControlGraph ctrlGraph = new ControlGraph(program);
        this.lv = new LV(program, ctrlGraph);
        //On initie cfltGraph comme un graph vide
        cfltGraph = new UnorientedGraph<>();
        ArrayList<Instruction> instructions = program.getInstructions();

        //On rajoute tout nos registres virtuels comme sommet de notre graph
        for (int i = 0; i < instructions.size(); i++) {
            Instruction instruction = instructions.get(i);
            //Rajouter un sommet Ri a notre graphe
            if (instruction instanceof UAL){
                UAL ual = (UAL) instruction;
                addVirtualVertex(ual.getSr1());
                addVirtualVertex(ual.getSr2());
                addVirtualVertex(ual.getDest());
            }
            else if (instruction instanceof UALi){
                UALi uali = (UALi) instruction;
                addVirtualVertex(uali.getSr());
                addVirtualVertex(uali.getDest());
            }
            else if (instruction instanceof Mem) {
                Mem mem = (Mem) instruction;
                addVirtualVertex(mem.getAddress());
                addVirtualVertex(mem.getDest());
            }
            else if (instruction instanceof CondJump){
                CondJump condJump = (CondJump) instruction;
                addVirtualVertex(condJump.getSr1());
                addVirtualVertex(condJump.getSr2());
            } else if (instruction instanceof IO) {
                IO io = (IO) instruction;
                addVirtualVertex(io.getReg());
            }
        }
        

        HashMap<Instruction, Set<Integer>> killMap = lv.getKillMap();
        HashMap<Instruction, Set<Integer>> lvExits = lv.getLvExits();
        HashMap<Instruction, Set<Integer>> lvEntry = lv.getLvEntry();
        for(Instruction instruction : instructions){
            //On relie par une arête chaque registre défini (kill) à tous les registres vivants en sortie (lvExits) qui sont différents de lui
            for(int Rt : killMap.get(instruction)){
                if (isReserved(Rt)) continue;
                for(int Rj : lvExits.get(instruction)){
                    if(Rt != Rj && !isReserved(Rj)){cfltGraph.addEdge(Rt, Rj);}   
                }
            }

            //On relie egalement les paires de registres distincts présents en même temps dans lvEntry
            List<Integer> registres = new ArrayList<>(lvEntry.get(instruction));
            for (int i = 0; i < registres.size(); i++) {
                if (isReserved(registres.get(i))) continue;
                for (int j = i + 1; j < registres.size(); j++) {
                    if (isReserved(registres.get(j))) continue;
                    cfltGraph.addEdge(registres.get(i), registres.get(j));
                }
            }
        }

        //On colore le graph en utilisant la methode fournit
        cfltGraph.color(); 
    }

    /**
     * Permet d'ignorer les registres reserves (R0 = 0, R29/R30 = spill, R31 = SP)
     */
    public static boolean isReserved(int reg) {
        return reg == 0 || reg == 29 || reg == 30 || reg == 31;
    }

    private void addVirtualVertex(int reg) {
        if (!isReserved(reg)) {
            cfltGraph.addVertex(reg);
        }
    }

    /**
     * Getter de l'analyse de vivacite LV
     * @return LV
     */
    public LV getLv() {
        return lv;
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