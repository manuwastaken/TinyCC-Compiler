package tinycc.implementation;

import java.util.List;

import tinycc.asmgen.AsmGen;
import tinycc.asmgen.BranchInstruction;
import tinycc.asmgen.DataLabel;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.ImmediateInstruction;
import tinycc.asmgen.JumpInstruction;
import tinycc.asmgen.JumpRegisterInstruction;
import tinycc.asmgen.MemoryInstruction;
import tinycc.asmgen.RegisterInstruction;
import tinycc.asmgen.TextLabel;
import tinycc.implementation.expression.BinaryExp;
import tinycc.implementation.expression.CallExp;
import tinycc.implementation.expression.ConditionalExp;
import tinycc.implementation.expression.Expression;
import tinycc.implementation.expression.PrimaryExp;
import tinycc.implementation.expression.UnaryExp;
import tinycc.implementation.statement.AssertStatement;
import tinycc.implementation.statement.AssumeStatement;
import tinycc.implementation.statement.BlockStatement;
import tinycc.implementation.statement.DeclarationStatement;
import tinycc.implementation.statement.EmptyStatement;
import tinycc.implementation.statement.ExpressionStatement;
import tinycc.implementation.statement.IfStatement;
import tinycc.implementation.statement.ReturnStatement;
import tinycc.implementation.statement.Statement;
import tinycc.implementation.statement.WhileStatement;
import tinycc.implementation.type.FunctionType;
import tinycc.implementation.type.PointerType;
import tinycc.implementation.type.Type;
import tinycc.parser.Token;

/**
 * Walks the TinyC AST and emits RISC-V assembly through {@link AsmGen}.
 */
public class CodeGenerator {
	private static final GPRegister[] ARG_REGS = {
			GPRegister.A0, GPRegister.A1, GPRegister.A2, GPRegister.A3,
			GPRegister.A4, GPRegister.A5, GPRegister.A6, GPRegister.A7
	};

	private final AsmGen out;
	private final List<ExternalDeclaration> program;
	private final CodeGenContext ctx;

	public CodeGenerator(AsmGen out, List<ExternalDeclaration> program) {
		this.out = out;
		this.program = program;
		this.ctx = new CodeGenContext(out);
	}

	public void generate() {
		if (program == null) {
			throw new IllegalStateException("parseTranslationUnit must be called before generateCode");
		}

		for (ExternalDeclaration ext : program) {
			if (ext.isGlobalVariable()) {
				DataLabel label = ctx.getGlobalLabel(ext.getName().getText());
				out.emitWord(label, 0);
			} else {
				ctx.getFunctionLabel(ext.getName().getText());
			}
		}

		for (ExternalDeclaration ext : program) {
			if (ext.isFunctionDefinition()) {
				generateFunction(ext);
			}
		}
	}

	private void generateFunction(ExternalDeclaration func) {
		ctx.clearLocals();
		ctx.setCurrentFunction((FunctionType) func.getType());

		List<Token> paramNames = func.getParameterNames();
		if (paramNames != null) {
			for (Token param : paramNames) {
				if (param != null) {
					ctx.allocateLocal(param.getText());
				}
			}
		}
		allocateLocals(func.getBody());

		int frameSize = ctx.getFrameSize();
		TextLabel fnLabel = ctx.getFunctionLabel(func.getName().getText());
		TextLabel returnLabel = out.makeUniqueTextLabel("ret");
		ctx.setReturnLabel(returnLabel);

		out.emitLabel(fnLabel);
		emitAddi(GPRegister.SP, GPRegister.SP, -frameSize);
		out.emitInstruction(MemoryInstruction.SW, GPRegister.RA, null, frameSize - 4, GPRegister.SP);
		out.emitInstruction(MemoryInstruction.SW, GPRegister.S0, null, frameSize - 8, GPRegister.SP);
		emitAddi(GPRegister.S0, GPRegister.SP, frameSize);

		if (paramNames != null) {
			for (int i = 0; i < paramNames.size(); i++) {
				Token param = paramNames.get(i);
				if (param == null) {
					continue;
				}
				int offset = ctx.getLocalOffset(param.getText());
				GPRegister src = i < ARG_REGS.length ? ARG_REGS[i] : GPRegister.A0;
				out.emitInstruction(MemoryInstruction.SW, src, null, offset, GPRegister.S0);
			}
		}

		generateStatement(func.getBody());

		out.emitLabel(returnLabel);
		out.emitInstruction(MemoryInstruction.LW, GPRegister.RA, null, frameSize - 4, GPRegister.SP);
		out.emitInstruction(MemoryInstruction.LW, GPRegister.S0, null, frameSize - 8, GPRegister.SP);
		emitAddi(GPRegister.SP, GPRegister.SP, frameSize);
		out.emitInstruction(JumpRegisterInstruction.JR, GPRegister.RA);
	}

	private void allocateLocals(Statement stmt) {
		if (stmt instanceof BlockStatement) {
			for (Statement inner : ((BlockStatement) stmt).getStatements()) {
				allocateLocals(inner);
			}
		} else if (stmt instanceof DeclarationStatement) {
			ctx.allocateLocal(((DeclarationStatement) stmt).getName().getText());
		} else if (stmt instanceof IfStatement) {
			IfStatement ifStmt = (IfStatement) stmt;
			allocateLocals(ifStmt.getConsequence());
			if (ifStmt.getAlternative() != null) {
				allocateLocals(ifStmt.getAlternative());
			}
		} else if (stmt instanceof WhileStatement) {
			allocateLocals(((WhileStatement) stmt).getBody());
		}
	}

	private void generateStatement(Statement stmt) {
		if (stmt == null || stmt instanceof EmptyStatement) {
			return;
		}
		if (stmt instanceof BlockStatement) {
			for (Statement inner : ((BlockStatement) stmt).getStatements()) {
				generateStatement(inner);
			}
			return;
		}
		if (stmt instanceof DeclarationStatement) {
			DeclarationStatement decl = (DeclarationStatement) stmt;
			if (decl.getInit() != null) {
				GPRegister value = ctx.allocTemp();
				generateExpression(decl.getInit(), value);
				out.emitInstruction(MemoryInstruction.SW, value, null, ctx.getLocalOffset(decl.getName().getText()),
						GPRegister.S0);
				ctx.freeTemp();
			}
			return;
		}
		if (stmt instanceof ExpressionStatement) {
			GPRegister tmp = ctx.allocTemp();
			generateExpression(((ExpressionStatement) stmt).getExpression(), tmp);
			ctx.freeTemp();
			return;
		}
		if (stmt instanceof IfStatement) {
			generateIf((IfStatement) stmt);
			return;
		}
		if (stmt instanceof WhileStatement) {
			generateWhile((WhileStatement) stmt);
			return;
		}
		if (stmt instanceof ReturnStatement) {
			ReturnStatement ret = (ReturnStatement) stmt;
			if (ret.getExpression() != null) {
				generateExpression(ret.getExpression(), GPRegister.A0);
			}
			out.emitInstruction(JumpInstruction.J, ctx.getReturnLabel());
			return;
		}
		if (stmt instanceof AssertStatement) {
			GPRegister tmp = ctx.allocTemp();
			generateExpression(((AssertStatement) stmt).getCondition(), tmp);
			ctx.freeTemp();
			return;
		}
		if (stmt instanceof AssumeStatement) {
			GPRegister tmp = ctx.allocTemp();
			generateExpression(((AssumeStatement) stmt).getCondition(), tmp);
			ctx.freeTemp();
		}
	}

	private void generateIf(IfStatement ifStmt) {
		GPRegister cond = ctx.allocTemp();
		generateExpression(ifStmt.getCondition(), cond);
		TextLabel elseLabel = out.makeUniqueTextLabel("else");
		TextLabel endLabel = out.makeUniqueTextLabel("endif");
		out.emitInstruction(BranchInstruction.BEQ, cond, GPRegister.ZERO, elseLabel);
		ctx.freeTemp();
		generateStatement(ifStmt.getConsequence());
		if (ifStmt.getAlternative() != null) {
			out.emitInstruction(JumpInstruction.J, endLabel);
			out.emitLabel(elseLabel);
			generateStatement(ifStmt.getAlternative());
			out.emitLabel(endLabel);
		} else {
			out.emitLabel(elseLabel);
		}
	}

	private void generateWhile(WhileStatement whileStmt) {
		TextLabel begin = out.makeUniqueTextLabel("loop");
		TextLabel end = out.makeUniqueTextLabel("endloop");
		out.emitLabel(begin);
		GPRegister cond = ctx.allocTemp();
		generateExpression(whileStmt.getCondition(), cond);
		out.emitInstruction(BranchInstruction.BEQ, cond, GPRegister.ZERO, end);
		ctx.freeTemp();
		generateStatement(whileStmt.getBody());
		out.emitInstruction(JumpInstruction.J, begin);
		out.emitLabel(end);
	}

	private void generateExpression(Expression expr, GPRegister target) {
		if (expr instanceof PrimaryExp) {
			generatePrimary((PrimaryExp) expr, target);
			return;
		}
		if (expr instanceof UnaryExp) {
			generateUnary((UnaryExp) expr, target);
			return;
		}
		if (expr instanceof BinaryExp) {
			generateBinary((BinaryExp) expr, target);
			return;
		}
		if (expr instanceof CallExp) {
			generateCall((CallExp) expr, target);
			return;
		}
		if (expr instanceof ConditionalExp) {
			generateConditional((ConditionalExp) expr, target);
			return;
		}
		loadImm(target, 0);
	}

	private void generatePrimary(PrimaryExp primary, GPRegister target) {
		switch (primary.getKind()) {
		case INT_CONST:
			loadImm(target, Integer.parseInt(primary.getToken().getText()));
			return;
		case CHAR_CONST:
			loadImm(target, parseCharConstant(primary.getToken().getText()));
			return;
		case STRING_CONST:
			DataLabel str = ctx.getStringLabel(primary.getToken().getText());
			if (!emittedString(str)) {
				out.emitASCIIZ(str, primary.getToken().getText());
			}
			out.emitInstruction(MemoryInstruction.LA, target, str, null);
			return;
		case VAR:
			String name = primary.getName();
			if (ctx.hasLocal(name)) {
				loadFromAddress(target, null, ctx.getLocalOffset(name), GPRegister.S0, primary.getType());
			} else if (ctx.hasGlobalLabel(name)) {
				GPRegister addr = ctx.allocTemp();
				out.emitInstruction(MemoryInstruction.LA, addr, ctx.getGlobalLabel(name), null);
				loadFromAddress(target, null, 0, addr, primary.getType());
				ctx.freeTemp();
			} else {
				out.emitInstruction(MemoryInstruction.LA, target, ctx.getFunctionLabel(name), null);
			}
			return;
		default:
			loadImm(target, 0);
		}
	}

	private boolean emittedString(DataLabel str) {
		return str.toString() != null && ctx.getStringLabels().containsValue(str)
				&& alreadyEmitted(str);
	}

	private final java.util.Set<String> emittedStrings = new java.util.HashSet<String>();

	private boolean alreadyEmitted(DataLabel str) {
		if (emittedStrings.contains(str.toString())) {
			return true;
		}
		emittedStrings.add(str.toString());
		return false;
	}

	private void generateUnary(UnaryExp unary, GPRegister target) {
		String op = unary.getOperator();
		if ("sizeof".equals(op)) {
			Type t = unary.getTypeOperand() != null ? unary.getTypeOperand()
					: (unary.getOperand() != null ? unary.getOperand().getType() : null);
			loadImm(target, t == null ? 4 : t.getSize());
			return;
		}
		if ("&".equals(op)) {
			generateAddress(unary.getOperand(), target);
			return;
		}
		if ("*".equals(op)) {
			generateExpression(unary.getOperand(), target);
			loadFromAddress(target, null, 0, target, unary.getType());
			return;
		}
		generateExpression(unary.getOperand(), target);
		if ("-".equals(op)) {
			out.emitInstruction(RegisterInstruction.SUB, target, GPRegister.ZERO, target);
		} else if ("~".equals(op)) {
			out.emitInstruction(RegisterInstruction.NOT, target);
		} else if ("!".equals(op)) {
			TextLabel one = out.makeUniqueTextLabel("not1");
			TextLabel end = out.makeUniqueTextLabel("notend");
			out.emitInstruction(BranchInstruction.BEQ, target, GPRegister.ZERO, one);
			loadImm(target, 0);
			out.emitInstruction(JumpInstruction.J, end);
			out.emitLabel(one);
			loadImm(target, 1);
			out.emitLabel(end);
		} else if ("+".equals(op)) {
			// unary plus: value already in target
		}
	}

	private void generateBinary(BinaryExp binary, GPRegister target) {
		String op = binary.getOperator();
		if ("=".equals(op)) {
			generateAssignment(binary, target);
			return;
		}
		if ("&&".equals(op)) {
			generateShortCircuit(binary, target, true);
			return;
		}
		if ("||".equals(op)) {
			generateShortCircuit(binary, target, false);
			return;
		}

		GPRegister left = target;
		boolean preserveLeft = containsCall(binary.getRight());
		if (preserveLeft) {
			left = ctx.allocTemp();
		}
		generateExpression(binary.getLeft(), left);
		GPRegister right = ctx.allocTemp();
		generateExpression(binary.getRight(), right);
		if (preserveLeft) {
			move(target, left);
			ctx.freeTemp();
		}

		if ("+".equals(op) || "-".equals(op)) {
			scalePointerOperand(binary, target, right);
			out.emitInstruction("+".equals(op) ? RegisterInstruction.ADD : RegisterInstruction.SUB, target, target,
					right);
		} else if ("*".equals(op)) {
			out.emitInstruction(RegisterInstruction.MUL, target, target, right);
		} else if ("/".equals(op)) {
			out.emitInstruction(RegisterInstruction.DIV, target, target, right);
		} else if ("%".equals(op)) {
			out.emitInstruction(RegisterInstruction.REM, target, target, right);
		} else if ("==".equals(op) || "!=".equals(op)) {
			out.emitInstruction(RegisterInstruction.XOR, target, target, right);
			setFromZero(target, "==".equals(op));
		} else if ("<".equals(op)) {
			out.emitInstruction(RegisterInstruction.SLT, target, target, right);
		} else if (">".equals(op)) {
			out.emitInstruction(RegisterInstruction.SLT, target, right, target);
		} else if ("<=".equals(op)) {
			out.emitInstruction(RegisterInstruction.SLT, target, right, target);
			setFromZero(target, true);
		} else if (">=".equals(op)) {
			out.emitInstruction(RegisterInstruction.SLT, target, target, right);
			setFromZero(target, true);
		}
		ctx.freeTemp();
	}

	private boolean containsCall(Expression expr) {
		if (expr instanceof CallExp) {
			return true;
		}
		if (expr instanceof BinaryExp) {
			BinaryExp binary = (BinaryExp) expr;
			return containsCall(binary.getLeft()) || containsCall(binary.getRight());
		}
		if (expr instanceof UnaryExp) {
			return containsCall(((UnaryExp) expr).getOperand());
		}
		if (expr instanceof ConditionalExp) {
			ConditionalExp conditional = (ConditionalExp) expr;
			return containsCall(conditional.getCondition())
					|| containsCall(conditional.getConsequence())
					|| containsCall(conditional.getAlternative());
		}
		return false;
	}

	private void scalePointerOperand(BinaryExp binary, GPRegister leftReg, GPRegister rightReg) {
		Type leftType = binary.getLeft().getType();
		Type rightType = binary.getRight().getType();
		if (leftType != null && leftType.isPointer() && rightType != null && rightType.isInteger()) {
			int size = ((PointerType) leftType).getPointsTo().getSize();
			scaleBySize(rightReg, size);
		} else if ("+".equals(binary.getOperator()) && rightType != null && rightType.isPointer()
				&& leftType != null && leftType.isInteger()) {
			int size = ((PointerType) rightType).getPointsTo().getSize();
			scaleBySize(leftReg, size);
		} else if ("-".equals(binary.getOperator()) && leftType != null && leftType.isPointer()
				&& rightType != null && rightType.isPointer()) {
			int size = ((PointerType) leftType).getPointsTo().getSize();
			out.emitInstruction(RegisterInstruction.SUB, leftReg, leftReg, rightReg);
			loadImm(rightReg, 0);
			if (size == 4) {
				out.emitInstruction(ImmediateInstruction.SRAI, leftReg, 2);
			} else if (size != 1 && size != 0) {
				GPRegister divisor = ctx.allocTemp();
				loadImm(divisor, size);
				out.emitInstruction(RegisterInstruction.DIV, leftReg, leftReg, divisor);
				ctx.freeTemp();
			}
			loadImm(rightReg, 0);
		}
	}

	private void scaleBySize(GPRegister reg, int size) {
		if (size == 4) {
			out.emitInstruction(ImmediateInstruction.SLLI, reg, 2);
		} else if (size == 2) {
			out.emitInstruction(ImmediateInstruction.SLLI, reg, 1);
		} else if (size != 1 && size > 0) {
			GPRegister factor = ctx.allocTemp();
			loadImm(factor, size);
			out.emitInstruction(RegisterInstruction.MUL, reg, reg, factor);
			ctx.freeTemp();
		}
	}

	private void setFromZero(GPRegister target, boolean equalToZero) {
		TextLabel hit = out.makeUniqueTextLabel("setz");
		TextLabel end = out.makeUniqueTextLabel("setzend");
		out.emitInstruction(BranchInstruction.BEQ, target, GPRegister.ZERO, hit);
		loadImm(target, equalToZero ? 0 : 1);
		out.emitInstruction(JumpInstruction.J, end);
		out.emitLabel(hit);
		loadImm(target, equalToZero ? 1 : 0);
		out.emitLabel(end);
	}

	private void generateShortCircuit(BinaryExp binary, GPRegister target, boolean isAnd) {
		generateExpression(binary.getLeft(), target);
		TextLabel end = out.makeUniqueTextLabel(isAnd ? "andend" : "orend");
		if (isAnd) {
			out.emitInstruction(BranchInstruction.BEQ, target, GPRegister.ZERO, end);
		} else {
			out.emitInstruction(BranchInstruction.BNE, target, GPRegister.ZERO, end);
		}
		generateExpression(binary.getRight(), target);
		out.emitLabel(end);
	}

	private void generateAssignment(BinaryExp binary, GPRegister target) {
		generateExpression(binary.getRight(), target);
		Expression left = binary.getLeft();
		if (left instanceof PrimaryExp && ((PrimaryExp) left).getKind() == PrimaryExp.Kind.VAR) {
			String name = ((PrimaryExp) left).getName();
			if (ctx.hasLocal(name)) {
				storeToAddress(target, null, ctx.getLocalOffset(name), GPRegister.S0, left.getType());
			} else {
				GPRegister addr = ctx.allocTemp();
				out.emitInstruction(MemoryInstruction.LA, addr, ctx.getGlobalLabel(name), null);
				storeToAddress(target, null, 0, addr, left.getType());
				ctx.freeTemp();
			}
			return;
		}
		GPRegister addr = ctx.allocTemp();
		generateAddress(left, addr);
		storeToAddress(target, null, 0, addr, left.getType());
		ctx.freeTemp();
	}

	private void generateCall(CallExp call, GPRegister target) {
		List<Expression> args = call.getArguments();
		GPRegister[] argTemps = new GPRegister[args.size()];
		for (int i = 0; i < args.size(); i++) {
			argTemps[i] = ctx.allocTemp();
			generateExpression(args.get(i), argTemps[i]);
		}
		for (int i = 0; i < args.size() && i < ARG_REGS.length; i++) {
			move(ARG_REGS[i], argTemps[i]);
		}
		for (int i = args.size() - 1; i >= 0; i--) {
			ctx.freeTemp();
		}

		saveTemps();
		Expression callee = call.getCallee();
		if (callee instanceof PrimaryExp && ((PrimaryExp) callee).getKind() == PrimaryExp.Kind.VAR) {
			out.emitInstruction(JumpInstruction.JAL, ctx.getFunctionLabel(((PrimaryExp) callee).getName()));
		} else {
			GPRegister addr = ctx.allocTemp();
			generateExpression(callee, addr);
			out.emitInstruction(JumpRegisterInstruction.JALR, addr);
			ctx.freeTemp();
		}
		restoreTemps();
		if (target != GPRegister.A0) {
			move(target, GPRegister.A0);
		}
	}

	private void generateConditional(ConditionalExp cond, GPRegister target) {
		generateExpression(cond.getCondition(), target);
		TextLabel elseLabel = out.makeUniqueTextLabel("condelse");
		TextLabel endLabel = out.makeUniqueTextLabel("condend");
		out.emitInstruction(BranchInstruction.BEQ, target, GPRegister.ZERO, elseLabel);
		generateExpression(cond.getConsequence(), target);
		out.emitInstruction(JumpInstruction.J, endLabel);
		out.emitLabel(elseLabel);
		generateExpression(cond.getAlternative(), target);
		out.emitLabel(endLabel);
	}

	private void generateAddress(Expression expr, GPRegister target) {
		if (expr instanceof PrimaryExp && ((PrimaryExp) expr).getKind() == PrimaryExp.Kind.VAR) {
			String name = ((PrimaryExp) expr).getName();
			if (ctx.hasLocal(name)) {
				emitAddi(target, GPRegister.S0, ctx.getLocalOffset(name));
			} else {
				out.emitInstruction(MemoryInstruction.LA, target, ctx.getGlobalLabel(name), null);
			}
			return;
		}
		if (expr instanceof UnaryExp && "*".equals(((UnaryExp) expr).getOperator())) {
			generateExpression(((UnaryExp) expr).getOperand(), target);
			return;
		}
		if (expr instanceof BinaryExp && "=".equals(((BinaryExp) expr).getOperator())) {
			generateExpression(expr, target);
			generateAddress(((BinaryExp) expr).getLeft(), target);
			return;
		}
		generateExpression(expr, target);
	}

	private void loadFromAddress(GPRegister dest, DataLabel label, int offset, GPRegister base, Type type) {
		MemoryInstruction insn = (type != null && type.isInteger() && type.getSize() == 1)
				? MemoryInstruction.LB
				: MemoryInstruction.LW;
		out.emitInstruction(insn, dest, label, offset, base);
	}

	private void storeToAddress(GPRegister src, DataLabel label, int offset, GPRegister base, Type type) {
		MemoryInstruction insn = (type != null && type.isInteger() && type.getSize() == 1)
				? MemoryInstruction.SB
				: MemoryInstruction.SW;
		out.emitInstruction(insn, src, label, offset, base);
	}

	private void saveTemps() {
		GPRegister[] temps = ctx.getTempRegs();
		for (int i = 0; i < temps.length; i++) {
			out.emitInstruction(MemoryInstruction.SW, temps[i], null, ctx.getSpillOffset(i), GPRegister.SP);
		}
	}

	private void restoreTemps() {
		GPRegister[] temps = ctx.getTempRegs();
		for (int i = 0; i < temps.length; i++) {
			out.emitInstruction(MemoryInstruction.LW, temps[i], null, ctx.getSpillOffset(i), GPRegister.SP);
		}
	}

	private void move(GPRegister dest, GPRegister src) {
		if (dest != src) {
			out.emitInstruction(RegisterInstruction.OR, dest, src, GPRegister.ZERO);
		}
	}

	private void emitAddi(GPRegister dest, GPRegister src, int imm) {
		if (imm >= -2048 && imm <= 2047) {
			out.emitInstruction(ImmediateInstruction.ADDI, dest, src, imm);
			return;
		}
		GPRegister tmp = dest == src ? ctx.allocTemp() : dest;
		loadImm(tmp, imm);
		out.emitInstruction(RegisterInstruction.ADD, dest, src, tmp);
		if (dest == src) {
			ctx.freeTemp();
		}
	}

	private void loadImm(GPRegister dest, int value) {
		if (value >= -2048 && value <= 2047) {
			out.emitInstruction(ImmediateInstruction.ADDI, dest, GPRegister.ZERO, value);
			return;
		}
		int a = (value >>> 22) & 0x3FF;
		int b = (value >>> 11) & 0x7FF;
		int c = value & 0x7FF;
		out.emitInstruction(ImmediateInstruction.ADDI, dest, GPRegister.ZERO, a);
		out.emitInstruction(ImmediateInstruction.SLLI, dest, 11);
		out.emitInstruction(ImmediateInstruction.ADDI, dest, dest, b);
		out.emitInstruction(ImmediateInstruction.SLLI, dest, 11);
		out.emitInstruction(ImmediateInstruction.ADDI, dest, dest, c);
	}

	private static int parseCharConstant(String text) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		if (text.length() == 1) {
			return text.charAt(0);
		}
		if (text.charAt(0) == '\\' && text.length() >= 2) {
			switch (text.charAt(1)) {
			case 'n':
				return '\n';
			case 't':
				return '\t';
			case 'r':
				return '\r';
			case '0':
				return 0;
			case '\\':
				return '\\';
			case '\'':
				return '\'';
			default:
				return text.charAt(1);
			}
		}
		return text.charAt(0);
	}
}
