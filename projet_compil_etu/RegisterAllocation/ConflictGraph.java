package RegisterAllocation;

import Asm.*;
import Asm.IO;
import Graph.UnorientedGraph;
import RegisterAllocation.ControlGraph;
import RegisterAllocation.LV;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

public class ConflictGraph{
    private UnorientedGraph<Integer> cfltGraph;

    public ConflictGraph(Program program){
        //On recupere le graph de controle et les LVentry/exit
        ControlGraph ctrlGraph = new ControlGraph(program);
        LV lv = new LV(program, ctrlGraph);
        //On initie cfltGraph comme un graph vide
        graph = new UnorientedGraph<>();
        //On rajoute tout nos registres virtuels comme sommet de notre graph
        for (int i = 0; i < instructions.size(); i++) {
           Instruction instruction = instructions.get(i);
            //TODO : Rajouter un sommet Ri a notre graphe
        }
        /*TODO : 
        pour chaque instruction i du graphe de controle
		Pour chaque registre Rj dans LVentry(i)
			Pour chaque registre Rt dans LVentry(i)[j:]
				Relier les sommet Rj et Rt dans notre graphe
		Pour chaque registre Rj dans LVexit(i)
			Pour chaque registre Rt dans LVexit(i)[j:]
				Relier les sommet Rj et Rt dans notre graphe
	    Colorer le graphe ( methode dj presente ) 
        */

    }

    //TODO : Getter pour la couleur ( registre virtuel en argument)
    //renvoie la couleur du registre dans notre graphe de conflit
    



}