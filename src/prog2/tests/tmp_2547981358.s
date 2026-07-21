	.globl _start
_start:
	jal     mainuidtanxgflhvcfirdn
	j       _start
	.globl fact
fact:
	addi    a0 zero 5040
	jr      ra
	.globl mainuidtanxgflhvcfirdn
mainuidtanxgflhvcfirdn:
	addi    sp sp -16
	sw      ra 12(sp)
	sw      s0 8(sp)
	addi    s0 sp 16
	addi    sp sp -4
	sw      t0 0(sp)
	addi    a0 zero 7
	jal     fact
	lw      t0 0(sp)
	addi    sp sp 4
	add     t0 a0 zero
	add     a0 t0 zero
	lw      ra -4(s0)
	lw      s0 -8(s0)
	addi    sp s0 0
	jr      ra
	lw      ra -4(s0)
	lw      s0 -8(s0)
	addi    sp s0 0
	jr      ra
