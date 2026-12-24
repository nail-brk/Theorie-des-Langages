package RegisterAllocation;

import java.util.ArrayList;

import Asm.*;
import Asm.IO;


public class RegisterAllocator {

    private static ConflictGraph cfltGraph;

    private RegisterAllocator() {}

    public static int getColor(int reg){
        return cfltGraph.getColor(reg) + 1;
    }

    public static Program allocate(Program program) {
        //On recupere le graph de conflit et les instructions
        cfltGraph = new ConflictGraph(program);
        ArrayList<Instruction> instructions = program.getInstructions();
        
        //On parcours les instruction pour modifier les registres en conséquence
        for (int i = 0; i < instructions.size(); i++) {
            Instruction instruction = instructions.remove(i);

            //Pour chaque type d'instruction, on recupere les couleur des registres et on verifie qu'on ne depasse pas 28
            //Si on depasse et que le registre est lu, on le charge avant l'instruction dans des registres temporaires
            //Si le registre est ecrit, on sauvegarde sa nouvelle valeur apres l'instruction
            int casePile;
            if (instruction instanceof UAL){
                UAL ual = (UAL) instruction;
                int Sr1 = getColor(ual.getSr1());
                int Sr2 = getColor(ual.getSr2());
                int Dest = getColor(ual.getDest());
                if(Sr1 > 28){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr1 - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.LD, 29, 30));

                    ual.setSr1(29);
                }
                else {
                    ual.setSr1(Sr1);
                }

                if(Sr2 > 28){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr2 - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.LD, 30, 30));

                    ual.setSr2(30);
                }
                else {
                    ual.setSr2(Sr2);
                }

                if(Dest > 28){
                    ual.setDest(29);
                    instructions.add(i++, ual);
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Dest - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.ST, 30, 29));
                }
                else{
                    ual.setDest(Dest);
                    instructions.add(i++, ual);
                }
                
                
            }
            else if (instruction instanceof UALi){
                UALi uali = (UALi) instruction;
                int Sr = getColor(uali.getSr());
                int Dest = getColor(uali.getDest());
                if(Sr > 28){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.LD, 29, 30));

                    uali.setSr(29);
                }
                else {
                    uali.setSr(Sr);
                }

                if(Dest > 28){
                    uali.setDest(29);
                    instructions.add(i++, uali);
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Dest - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.ST, 30, 29));
                }
                else{
                    uali.setDest(Dest);
                    instructions.add(i++, uali);
                }

            }
            else if (instruction instanceof Mem) {
                Mem mem = (Mem) instruction;
                int Adr = getColor(mem.getAddress());
                int Dest = getColor(mem.getDest());
                //L'adresse est forcement lu, on met ce bloc dans tt les cas
                if(Adr > 28){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Adr - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.LD, 29, 30));

                    mem.setAddress(29);
                }
                else{
                    mem.setAddress(Adr);
                }
                if(Dest > 28){
                    //Si on Load, Dest est en ecriture, mais si on store, Dest en lecture, on s'adapte donc
                    if(mem.getLabel().equals("LD")){
                        mem.setDest(30);
                        instructions.add(i++, mem);
                        //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                        casePile = Dest - 29;
                        
                        instructions.add(i++, new UALi(UALi.Op.ADD, 29, 31, casePile));
                        instructions.add(i++, new Mem(Mem.Op.ST, 30, 29));
                    }
                    else{
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Dest - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.LD, 30, 30));

                    mem.setDest(30);
                    instructions.add(i++, mem);
                    }
                }
                else{
                    mem.setDest(Dest);
                    instructions.add(i++, mem);
                }
            }
            else if (instruction instanceof CondJump){
                CondJump condJump = (CondJump) instruction;
                int Sr1 = getColor(condJump.getSr1());
                int Sr2 = getColor(condJump.getSr2());
                if(Sr1 > 28){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr1 - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.LD, 29, 30));

                    condJump.setSr1(29);
                }
                else {
                    condJump.setSr1(Sr1);
                }

                if(Sr2 > 28){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr2 - 29;

                    instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                    instructions.add(i++, new Mem(Mem.Op.LD, 30, 30));

                    condJump.setSr2(30);
                }
                else {
                    condJump.setSr2(Sr2);
                }

                instructions.add(i++, condJump);
                
            } else if (instruction instanceof IO) {
                IO io = (IO) instruction;
                int Adr = getColor(io.getReg());
                if(Adr > 28){
                    if (io.getLabel().equals("IN") || io.getLabel().equals("READ")){
                        io.setReg(29);
                        instructions.add(i++, io);
                        //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                        casePile = Adr - 29;

                        instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                        instructions.add(i++, new Mem(Mem.Op.ST, 30, 29));
                    }
                    else{
                        //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                        casePile = Adr - 29;

                        instructions.add(i++, new UALi(UALi.Op.ADD, 30, 31, casePile));
                        instructions.add(i++, new Mem(Mem.Op.LD, 29, 30));

                        io.setReg(29);
                        instructions.add(i++, io);
                    }
                }
                else {
                    io.setReg(Adr);
                    instructions.add(i++, io);
                }
            } else if (instruction instanceof JumpCall) {
                if (instruction.getLabel().equals("Call")){
                    //TODO : Gerer les call, a voir selon l'implementation du grp2
                }

                instructions.add(i++, instruction);

            } else if (instruction instanceof Ret) {
                //TODO : Gerer les ret, a voir selon l'implementation du grp2
                
                
                instructions.add(i++, instruction);
            }else{
                instructions.add(i++, instruction);
            }
            

            i--;
        }

        return program;
    }

    
     
}

