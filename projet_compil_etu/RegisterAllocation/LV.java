package RegisterAllocation;

import Asm.*;
import Asm.IO;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

public class LV {
    private ArrayList<Instruction> instructions;
    private ControlGraph controlGraph;
    private HashMap<Instruction, Set<Integer>> lvEntry = new HashMap<>();
    private HashMap<Instruction, Set<Integer>> lvExits = new HashMap<>();
    private HashMap<Instruction, Set<Integer>> genMap = new HashMap<>();
    private HashMap<Instruction, Set<Integer>> killMap = new HashMap<>();

    public LV(Program program, ControlGraph controlGraph) {
        this.instructions = program.getInstructions();
        this.controlGraph = controlGraph;
        build();
    }

    private void build() {
        boolean changed = true;
        for (int i = 0; i < instructions.size(); i++) {
            Instruction instruction = instructions.get(i);
            genMap.put(instruction, getGen(instruction));
            killMap.put(instruction, getKill(instruction));
            lvEntry.put(instruction, new HashSet<>());
            lvExits.put(instruction, new HashSet<>());
            }
        while (changed) {
            changed = false;
            for(int i = 0; i < instructions.size(); i++) {
                Instruction instruction = instructions.get(i);
                Set<Integer> newExit = new HashSet<>();
                ArrayList<Instruction> nextInstructions = controlGraph.getNext(instruction);
                if(nextInstructions != null){
                    for(Instruction next :  nextInstructions){
                        newExit.addAll(lvEntry.get(next));
                    }
                }
                Set<Integer> newEntry = new HashSet<>(newExit);
                newEntry.removeAll(killMap.get(instruction));
                newEntry.addAll(genMap.get(instruction));
                if(!newEntry.equals(lvEntry.get(instruction))){
                    changed = true;
                }
                lvExits.put(instruction, newExit);
                lvEntry.put(instruction, newEntry);
            }
        }
    }

    private Set<Integer> getGen(Instruction instruction) {
        Set<Integer> gen = new HashSet<>();
        if (instruction instanceof UAL){
            UAL ual = (UAL) instruction;
            gen.add(ual.getSr1());
            gen.add(ual.getSr2());
        }
        else if (instruction instanceof UALi){
            UALi uali = (UALi) instruction;
            gen.add(uali.getSr());
        }
        else if (instruction instanceof Mem) {
            Mem mem = (Mem) instruction;
            gen.add(mem.getAddress());
            if ("ST".equals(mem.getName())) {
                gen.add(mem.getDest());
            }
        }
        else if (instruction instanceof CondJump){
            CondJump condJump = (CondJump) instruction;
            gen.add(condJump.getSr1());
            gen.add(condJump.getSr2());
        } else if (instruction instanceof IO) {
            IO io = (IO) instruction;
            if ("OUT".equals(io.getName()) || "PRINT".equals(io.getName())) {
                gen.add(io.getReg());
            }
        }
        return gen;
    }

    private Set<Integer> getKill(Instruction instruction) {
        Set<Integer> kill = new HashSet<>();
        if  (instruction instanceof UAL){
            kill.add(((UAL) instruction).getDest());
        }
        else if (instruction instanceof UALi){
            kill.add(((UALi) instruction).getDest());
        } else if (instruction instanceof Mem) {
            Mem mem = (Mem) instruction;
            if("LD".equals(mem.getName())) {
                kill.add(mem.getDest());
            }
        } else if (instruction instanceof IO) {
            IO io = (IO) instruction;
            if("IN".equals(io.getName()) || "READ".equals(io.getName())) {
                kill.add(io.getReg());
            }
        }
        return kill;
    }

    public HashMap<Instruction, Set<Integer>> getLvEntry() {
        return lvEntry;
    }

    public HashMap<Instruction, Set<Integer>> getLvExits() {
        return lvExits;
    }

    public HashMap<Instruction, Set<Integer>> getKillMap() {
        return killMap;
    }
}