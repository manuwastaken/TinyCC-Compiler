package tinycc.implementation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import tinycc.asmgen.AsmGen;
import tinycc.asmgen.DataLabel;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.TextLabel;
import tinycc.implementation.type.FunctionType;

public class CodeGenContext {
    private final AsmGen asmGen;
    private final Map<String, DataLabel> globalLabels = new HashMap<>();
    private final Map<String, TextLabel> functionLabels = new HashMap<>();
    private final Map<String, Integer> localOffsets = new HashMap<>();
    private final Map<String, DataLabel> stringLabels = new HashMap<>();

    private int nextLocalOffset = -12; // After $ra (fp-4) and old $fp (fp-8)
    private FunctionType currentFunction;

    // Temporary register pool (t0-t6)
    private final GPRegister[] tempRegs = {
            GPRegister.T0, GPRegister.T1, GPRegister.T2, GPRegister.T3,
            GPRegister.T4, GPRegister.T5, GPRegister.T6
    };
    private int tempRegSP = 0;
    private final List<GPRegister> activeTempRegisters = new ArrayList<>();

    public CodeGenContext(AsmGen asmGen) {
        this.asmGen = asmGen;
    }

    public AsmGen getAsmGen() {
        return asmGen;
    }

    public DataLabel getGlobalLabel(String name) {
        return globalLabels.computeIfAbsent(name, n -> asmGen.makeDataLabel(n));
    }

    public TextLabel getFunctionLabel(String name) {
        return functionLabels.computeIfAbsent(name, n -> asmGen.makeTextLabel(n));
    }

    public void registerFunctionLabel(String name, TextLabel label) {
        functionLabels.put(name, label);
    }

    public boolean hasFunctionLabel(String name) {
        return functionLabels.containsKey(name);
    }

    public int getLocalOffset(String name) {
        Integer offset = localOffsets.get(name);
        if (offset == null) {
            throw new IllegalStateException("Unknown local variable: " + name);
        }
        return offset;
    }

    public boolean hasLocal(String name) {
        return localOffsets.containsKey(name);
    }

    public void addLocal(String name, int offset) {
        localOffsets.put(name, offset);
    }

    public int allocateLocal(String name) {
        if (localOffsets.containsKey(name)) {
            return localOffsets.get(name);
        }
        int offset = nextLocalOffset;
        localOffsets.put(name, offset);
        nextLocalOffset -= 4; // 4-byte stack slot
        return offset;
    }

    public void clearLocals() {
        localOffsets.clear();
        nextLocalOffset = -12;
    }

    public GPRegister allocTemp() {
        if (tempRegSP >= tempRegs.length) {
            throw new RuntimeException("Out of temporary registers");
        }
        GPRegister tempReg = tempRegs[tempRegSP++];
        activeTempRegisters.add(tempReg);
        return tempReg;
    }

    public void freeTemp() {
        if (tempRegSP > 0) {
            tempRegSP--;
            if (!activeTempRegisters.isEmpty()) {
                activeTempRegisters.remove(activeTempRegisters.size() - 1);
            }
        }
    }

    public void freeTemps(int count) {
        tempRegSP = Math.max(0, tempRegSP - count);
        for (int i = 0; i < count && !activeTempRegisters.isEmpty(); i++) {
            activeTempRegisters.remove(activeTempRegisters.size() - 1);
        }
    }

    public List<GPRegister> getActiveTempRegisters() {
        return List.copyOf(activeTempRegisters);
    }

    public void setCurrentFunction(FunctionType ft) {
        this.currentFunction = ft;
    }

    public FunctionType getCurrentFunction() {
        return currentFunction;
    }

    /**
     * Calculates stack frame size aligned to a 16-byte boundary.
     */
    public int getFrameSize() {
        int totalNeeded = Math.abs(nextLocalOffset);
        return ((totalNeeded + 15) / 16) * 16;
    }

    public DataLabel getStringLabel(String text) {
        return stringLabels.computeIfAbsent(text, t -> asmGen.makeUniqueDataLabel("str"));
    }

    public Map<String, DataLabel> getStringLabels() {
        return stringLabels;
    }
}