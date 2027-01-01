package RegisterAllocation;

import java.util.ArrayList;
import java.util.Set;

import Asm.*;


public class RegisterAllocator {

    private static ConflictGraph cfltGraph;

    private RegisterAllocator() {}

    public static int getColor(int reg){
        if(ConflictGraph.isReserved(reg)){
            return reg;
        }
        int col = cfltGraph.getColor(reg);
        return (col == -1) ? reg : col + 1;
    }

    //Permet de ne pas perdre le label de l'instruction originale quand on insere des LD/ST avant
    private static void addInst(ArrayList<Instruction> instructions, int index, Instruction inst, String[] pendingLabel){
        if(pendingLabel[0] != null && !pendingLabel[0].isEmpty()){
            inst.setLabel(pendingLabel[0]);
            pendingLabel[0] = null;
        }
        instructions.add(index, inst);
    }

    public static Program allocate(Program program) {
        //On recupere le graph de conflit et les instructions
        cfltGraph = new ConflictGraph(program);
        ArrayList<Instruction> instructions = program.getInstructions();
        
        //On parcours les instruction pour modifier les registres en conséquence
        for (int i = 0; i < instructions.size(); i++) {
            Instruction instruction = instructions.remove(i);
            String[] pendingLabel = { instruction.getLabel() };
            instruction.setLabel("");

            //Pour chaque type d'instruction, on recupere les couleur des registres et on verifie qu'on ne depasse pas 28
            //Si on depasse et que le registre est lu, on le charge avant l'instruction dans des registres temporaires
            //Si le registre est ecrit, on sauvegarde sa nouvelle valeur apres l'instruction
            int casePile;
            if (instruction instanceof UAL){
                UAL ual = (UAL) instruction;
                int Sr1 = getColor(ual.getSr1());
                int Sr2 = getColor(ual.getSr2());
                int Dest = getColor(ual.getDest());
                if(Sr1 > 28 && !ConflictGraph.isReserved(Sr1)){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr1 - 29;

                    addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                    addInst(instructions, i++, new Mem(Mem.Op.LD, 29, 30), pendingLabel);

                    ual.setSr1(29);
                }
                else {
                    ual.setSr1(Sr1);
                }

                if(Sr2 > 28 && !ConflictGraph.isReserved(Sr2)){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr2 - 29;

                    addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                    addInst(instructions, i++, new Mem(Mem.Op.LD, 30, 30), pendingLabel);

                    ual.setSr2(30);
                }
                else {
                    ual.setSr2(Sr2);
                }

                if(Dest > 28 && !ConflictGraph.isReserved(Dest)){
                    ual.setDest(29);
                    addInst(instructions, i++, ual, pendingLabel);
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Dest - 29;

                    addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                    addInst(instructions, i++, new Mem(Mem.Op.ST, 29, 30), pendingLabel);
                }
                else{
                    ual.setDest(Dest);
                    addInst(instructions, i++, ual, pendingLabel);
                }
                
                
            }
            else if (instruction instanceof UALi){
                UALi uali = (UALi) instruction;
                int Sr = getColor(uali.getSr());
                int Dest = getColor(uali.getDest());
                if(Sr > 28 && !ConflictGraph.isReserved(Sr)){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr - 29;

                    addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                    addInst(instructions, i++, new Mem(Mem.Op.LD, 29, 30), pendingLabel);

                    uali.setSr(29);
                }
                else {
                    uali.setSr(Sr);
                }

                if(Dest > 28 && !ConflictGraph.isReserved(Dest)){
                    uali.setDest(29);
                    addInst(instructions, i++, uali, pendingLabel);
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Dest - 29;

                    addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                    addInst(instructions, i++, new Mem(Mem.Op.ST, 29, 30), pendingLabel);
                }
                else{
                    uali.setDest(Dest);
                    addInst(instructions, i++, uali, pendingLabel);
                }

            }
            else if (instruction instanceof Mem) {
                Mem mem = (Mem) instruction;
                int Adr = getColor(mem.getAddress());
                int Dest = getColor(mem.getDest());
                //L'adresse est forcement lu, on met ce bloc dans tt les cas
                if(Adr > 28 && !ConflictGraph.isReserved(Adr)){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Adr - 29;

                    addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                    addInst(instructions, i++, new Mem(Mem.Op.LD, 29, 30), pendingLabel);

                    mem.setAddress(29);
                }
                else{
                    mem.setAddress(Adr);
                }
                if(Dest > 28 && !ConflictGraph.isReserved(Dest)){
                    //Si on Load, Dest est en ecriture, mais si on store, Dest en lecture, on s'adapte donc
                    if("LD".equals(mem.getName())){
                        mem.setDest(30);
                        addInst(instructions, i++, mem, pendingLabel);
                        //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                        casePile = Dest - 29;
                        
                        addInst(instructions, i++, new UALi(UALi.Op.ADD, 29, 31, casePile), pendingLabel);
                        addInst(instructions, i++, new Mem(Mem.Op.ST, 30, 29), pendingLabel);
                    }
                    else{
                        //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                        casePile = Dest - 29;

                        addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                        addInst(instructions, i++, new Mem(Mem.Op.LD, 30, 30), pendingLabel);

                        mem.setDest(30);
                        addInst(instructions, i++, mem, pendingLabel);
                    }
                }
                else{
                    mem.setDest(Dest);
                    addInst(instructions, i++, mem, pendingLabel);
                }
            }
            else if (instruction instanceof CondJump){
                CondJump condJump = (CondJump) instruction;
                int Sr1 = getColor(condJump.getSr1());
                int Sr2 = getColor(condJump.getSr2());
                if(Sr1 > 28 && !ConflictGraph.isReserved(Sr1)){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr1 - 29;

                    addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                    addInst(instructions, i++, new Mem(Mem.Op.LD, 29, 30), pendingLabel);

                    condJump.setSr1(29);
                }
                else {
                    condJump.setSr1(Sr1);
                }

                if(Sr2 > 28 && !ConflictGraph.isReserved(Sr2)){
                    //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                    casePile = Sr2 - 29;

                    addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                    addInst(instructions, i++, new Mem(Mem.Op.LD, 30, 30), pendingLabel);

                    condJump.setSr2(30);
                }
                else {
                    condJump.setSr2(Sr2);
                }

                addInst(instructions, i++, condJump, pendingLabel);
                
            } else if (instruction instanceof IO) {
                IO io = (IO) instruction;
                int Adr = getColor(io.getReg());
                if(Adr > 28 && !ConflictGraph.isReserved(Adr)){
                    if ("IN".equals(io.getName()) || "READ".equals(io.getName())){
                        io.setReg(29);
                        addInst(instructions, i++, io, pendingLabel);
                        //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                        casePile = Adr - 29;

                        addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                        addInst(instructions, i++, new Mem(Mem.Op.ST, 29, 30), pendingLabel);
                    }
                    else{
                        //La variable casePile pourrais etre modifier a l'avenir celon l'utilisation de la pile du grp2
                        casePile = Adr - 29;

                        addInst(instructions, i++, new UALi(UALi.Op.ADD, 30, 31, casePile), pendingLabel);
                        addInst(instructions, i++, new Mem(Mem.Op.LD, 29, 30), pendingLabel);

                        io.setReg(29);
                        addInst(instructions, i++, io, pendingLabel);
                    }
                }
                else {
                    io.setReg(Adr);
                    addInst(instructions, i++, io, pendingLabel);
                }
            } else if (instruction instanceof JumpCall) {
                if ("CALL".equals(instruction.getName())){
                    //On recupere les registres vivants apres le CALL
                    Set<Integer> liveAfter = cfltGraph.getLv().getLvExits().get(instruction);
                    ArrayList<Integer> regsToSave = new ArrayList<>();

                    if(liveAfter != null){
                        for(int vReg : liveAfter){
                            //On ne sauvegarde pas la valeur de retour (REG_RET_VAL = 900)
                            if(vReg == 900) continue;
                            int pReg = getColor(vReg);
                            //On sauvegarde uniquement les registres physiques allouables (R1..R28), sans doublon
                            if(!ConflictGraph.isReserved(pReg) && pReg <= 28 && !regsToSave.contains(pReg)){
                                regsToSave.add(pReg);
                            }
                        }
                    }

                    //Sauvegarde caller-save avant le CALL (pile descendante sur R31)
                    for(int pReg : regsToSave){
                        addInst(instructions, i++, new UALi(UALi.Op.SUB, 31, 31, 1), pendingLabel);
                        addInst(instructions, i++, new Mem(Mem.Op.ST, pReg, 31), pendingLabel);
                    }

                    //Les sauvegardes recouvrent les arguments : on les recopie au sommet de pile
                    int nbArgs = ((JumpCall) instruction).getNbArgs();
                    int nbCopies = regsToSave.isEmpty() ? 0 : nbArgs;
                    for(int a = 0; a < nbCopies; a++){
                        //L'offset est constant car la pile grandit d'une case a chaque copie
                        addInst(instructions, i++, new UALi(UALi.Op.ADD, 29, 31, regsToSave.size() + nbArgs - 1), pendingLabel);
                        addInst(instructions, i++, new Mem(Mem.Op.LD, 29, 29), pendingLabel);
                        addInst(instructions, i++, new UALi(UALi.Op.SUB, 31, 31, 1), pendingLabel);
                        addInst(instructions, i++, new Mem(Mem.Op.ST, 29, 31), pendingLabel);
                    }

                    //Le CALL lui-meme
                    addInst(instructions, i++, instruction, pendingLabel);

                     //On depile les copies des arguments avant de restaurer
                    if(nbCopies > 0){
                        addInst(instructions, i++, new UALi(UALi.Op.ADD, 31, 31, nbCopies), pendingLabel);
                    }


                    //Restauration apres le CALL (ordre inverse LIFO)
                    for(int k = regsToSave.size() - 1; k >= 0; k--){
                        int pReg = regsToSave.get(k);
                        addInst(instructions, i++, new Mem(Mem.Op.LD, pReg, 31), pendingLabel);
                        addInst(instructions, i++, new UALi(UALi.Op.ADD, 31, 31, 1), pendingLabel);
                    }
                }
                else{
                    addInst(instructions, i++, instruction, pendingLabel);
                }

            } else if (instruction instanceof Ret) {
                //L'adresse de retour est geree nativement par le simulateur et la valeur de retour est dans R900
                addInst(instructions, i++, instruction, pendingLabel);
            }else{
                addInst(instructions, i++, instruction, pendingLabel);
            }
            

            i--;
        }

        return program;
    }

    
     
}