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

/**
 * Per-function and per-module state for RISC-V code generation.
 */
public class CodeGenContext {
	private static final int SPILL_SLOTS = 8;

	private final AsmGen asmGen;
	private final Map<String, DataLabel> globalLabels = new HashMap<String, DataLabel>();
	private final Map<String, TextLabel> functionLabels = new HashMap<String, TextLabel>();
	private final Map<String, Integer> localOffsets = new HashMap<String, Integer>();
	private final Map<String, DataLabel> stringLabels = new HashMap<String, DataLabel>();

	private int nextLocalOffset = -12;
	private FunctionType currentFunction;
	private TextLabel returnLabel;

	private final GPRegister[] tempRegs = {
			GPRegister.T0, GPRegister.T1, GPRegister.T2, GPRegister.T3,
			GPRegister.T4, GPRegister.T5, GPRegister.T6
	};
	private int tempRegSP = 0;
	private final List<GPRegister> activeTempRegisters = new ArrayList<GPRegister>();

	public CodeGenContext(AsmGen asmGen) {
		this.asmGen = asmGen;
	}

	public AsmGen getAsmGen() {
		return asmGen;
	}

	public DataLabel getGlobalLabel(String name) {
		DataLabel existing = globalLabels.get(name);
		if (existing != null) {
			return existing;
		}
		DataLabel created = asmGen.makeDataLabel(name);
		globalLabels.put(name, created);
		return created;
	}

	public boolean hasGlobalLabel(String name) {
		return globalLabels.containsKey(name);
	}

	public TextLabel getFunctionLabel(String name) {
		TextLabel existing = functionLabels.get(name);
		if (existing != null) {
			return existing;
		}
		TextLabel created = asmGen.makeTextLabel(name);
		functionLabels.put(name, created);
		return created;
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

	public int allocateLocal(String name) {
		if (localOffsets.containsKey(name)) {
			return localOffsets.get(name);
		}
		int offset = nextLocalOffset;
		localOffsets.put(name, offset);
		nextLocalOffset -= 4;
		return offset;
	}

	public void clearLocals() {
		localOffsets.clear();
		nextLocalOffset = -12;
		tempRegSP = 0;
		activeTempRegisters.clear();
		returnLabel = null;
		currentFunction = null;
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

	public GPRegister[] getTempRegs() {
		return tempRegs;
	}

	public int getSpillOffset(int tempIndex) {
		return tempIndex * 4;
	}

	public int getSpillSlotCount() {
		return SPILL_SLOTS;
	}

	public void setCurrentFunction(FunctionType ft) {
		this.currentFunction = ft;
	}

	public FunctionType getCurrentFunction() {
		return currentFunction;
	}

	public void setReturnLabel(TextLabel returnLabel) {
		this.returnLabel = returnLabel;
	}

	public TextLabel getReturnLabel() {
		return returnLabel;
	}

	public int getFrameSize() {
		int totalNeeded = Math.abs(nextLocalOffset) + SPILL_SLOTS * 4;
		return ((totalNeeded + 15) / 16) * 16;
	}

	public DataLabel getStringLabel(String text) {
		DataLabel existing = stringLabels.get(text);
		if (existing != null) {
			return existing;
		}
		DataLabel created = asmGen.makeUniqueDataLabel("str");
		stringLabels.put(text, created);
		return created;
	}

	public Map<String, DataLabel> getStringLabels() {
		return stringLabels;
	}
}
