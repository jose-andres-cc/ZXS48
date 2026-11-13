## Z80 emulation

The [Zilog Z80 CPU](https://en.wikipedia.org/wiki/Zilog_Z80) emulation has a classic design with instruction-level granularity. Instruction-level granularity implies that the execution of a given instruction cannot stop until all its internal M-cycles have been processed (i.e., instructions are not divided into micro-operations). Moreover, registers are modified only once per instruction and the T-state counter is updated after a full instruction has been executed.

That said, instructions, flags, memory accesses, interrupts, clock cycles, etc., try to be  emulated accurately according to the available technical documentation.

The Z80 emulation passes the following major test suites:

### Z80 Instruction Set Exerciser, by Frank D. Cringle

Frank Cringle's _Z80 Instruction Set Exerciser_ attempts to execute every Z80 opcode, putting them through a cycle of tests and comparing the results to actual results from running the code on a real Z80. The exerciser is supplied with Frank's [Yaze](ftp://ftp.ping.de/pub/misc/emulators/yaze-1.10.tar.gz) (Yet Another Z80 Emulator). It is often difficult to track down, so [Jonathan Graham Harston](https://mdfs.net/User/JGH) put it together [here](https://mdfs.net/Software/Z80/Exerciser), as well as [some conversions](https://mdfs.net/Software/Z80/Exerciser/Spectrum). The latest release of Yaze is available at [Andreas Gerlich's website](https://www.mathematik.uni-ulm.de/users/ag/yaze-ag).

<details>
	<summary>Results Frank Cringle's version (executed outside CP/M using <a href="src/aux_code/Z80TestZex.md">Z80TestZex</a>)</summary>
	<table>
		<tr>
			<td align="center" valign="top">
				<a href="roms/test/FDC_tests/prelim.com">prelim.com</a><br>
				<sup>Preliminary testing of the minimum required instruction set.</sup><br>
				<a href="roms/test/FDC_tests/zexdoc.cim">zexdoc.cim</a><br>
				<sup>Tests officially documented flag effects.</sup><br>
				<a href="roms/test/FDC_tests/zexall.cim">zexall.cim</a><br>
				<sup>Tests all flag changes.</sup>
			</td>
		</tr>
		<tr>
			<td align="left" valign="top">
				<div class="snippet-clipboard-content notranslate position-relative overflow-auto" >
				<pre class="notranslate">
<code>Z80TestZex - Frank Cringle's Z80 Instruction Set Exerciser
Z80 processor + 64 KB RAM + CharDevice
*** Launching tests...
*** TEST: roms/test/FDC_tests/prelim.com
Preliminary tests complete
*** FINISHED TEST: roms/test/FDC_tests/prelim.com
*** TEST: roms/test/FDC_tests/zexdoc.cim
Z80doc instruction exerciser
&lt;adc,sbc&gt; hl,&lt;bc,de,hl,sp&gt;....  OK
add hl,&lt;bc,de,hl,sp&gt;..........  OK
add ix,&lt;bc,de,ix,sp&gt;..........  OK
add iy,&lt;bc,de,iy,sp&gt;..........  OK
aluop a,nn....................  OK
aluop a,&lt;b,c,d,e,h,l,(hl),a&gt;..  OK
aluop a,&lt;ixh,ixl,iyh,iyl&gt;.....  OK
aluop a,(&lt;ix,iy&gt;+1)...........  OK
bit n,(&lt;ix,iy&gt;+1).............  OK
bit n,&lt;b,c,d,e,h,l,(hl),a&gt;....  OK
cpd&lt;r&gt;........................  OK
cpi&lt;r&gt;........................  OK
&lt;daa,cpl,scf,ccf&gt;.............  OK
&lt;inc,dec&gt; a...................  OK
&lt;inc,dec&gt; b...................  OK
&lt;inc,dec&gt; bc..................  OK
&lt;inc,dec&gt; c...................  OK
&lt;inc,dec&gt; d...................  OK
&lt;inc,dec&gt; de..................  OK
&lt;inc,dec&gt; e...................  OK
&lt;inc,dec&gt; h...................  OK
&lt;inc,dec&gt; hl..................  OK
&lt;inc,dec&gt; ix..................  OK
&lt;inc,dec&gt; iy..................  OK
&lt;inc,dec&gt; l...................  OK
&lt;inc,dec&gt; (hl)................  OK
&lt;inc,dec&gt; sp..................  OK
&lt;inc,dec&gt; (&lt;ix,iy&gt;+1).........  OK
&lt;inc,dec&gt; ixh.................  OK
&lt;inc,dec&gt; ixl.................  OK
&lt;inc,dec&gt; iyh.................  OK
&lt;inc,dec&gt; iyl.................  OK
ld &lt;bc,de&gt;,(nnnn).............  OK
ld hl,(nnnn)..................  OK
ld sp,(nnnn)..................  OK
ld &lt;ix,iy&gt;,(nnnn).............  OK
ld (nnnn),&lt;bc,de&gt;.............  OK
ld (nnnn),hl..................  OK
ld (nnnn),sp..................  OK
ld (nnnn),&lt;ix,iy&gt;.............  OK
ld &lt;bc,de,hl,sp&gt;,nnnn.........  OK
ld &lt;ix,iy&gt;,nnnn...............  OK
ld a,&lt;(bc),(de)&gt;..............  OK
ld &lt;b,c,d,e,h,l,(hl),a&gt;,nn....  OK
ld (&lt;ix,iy&gt;+1),nn.............  OK
ld &lt;b,c,d,e&gt;,(&lt;ix,iy&gt;+1)......  OK
ld &lt;h,l&gt;,(&lt;ix,iy&gt;+1)..........  OK
ld a,(&lt;ix,iy&gt;+1)..............  OK
ld &lt;ixh,ixl,iyh,iyl&gt;,nn.......  OK
ld &lt;bcdehla&gt;,&lt;bcdehla&gt;........  OK
ld &lt;bcdexya&gt;,&lt;bcdexya&gt;........  OK
ld a,(nnnn) / ld (nnnn),a.....  OK
ldd&lt;r&gt; (1)....................  OK
ldd&lt;r&gt; (2)....................  OK
ldi&lt;r&gt; (1)....................  OK
ldi&lt;r&gt; (2)....................  OK
neg...........................  OK
&lt;rrd,rld&gt;.....................  OK
&lt;rlca,rrca,rla,rra&gt;...........  OK
shf/rot (&lt;ix,iy&gt;+1)...........  OK
shf/rot &lt;b,c,d,e,h,l,(hl),a&gt;..  OK
&lt;set,res&gt; n,&lt;bcdehl(hl)a&gt;.....  OK
&lt;set,res&gt; n,(&lt;ix,iy&gt;+1).......  OK
ld (&lt;ix,iy&gt;+1),&lt;b,c,d,e&gt;......  OK
ld (&lt;ix,iy&gt;+1),&lt;h,l&gt;..........  OK
ld (&lt;ix,iy&gt;+1),a..............  OK
ld (&lt;bc,de&gt;),a................  OK
Tests complete
*** FINISHED TEST: roms/test/FDC_tests/zexdoc.cim
*** TEST: roms/test/FDC_tests/zexall.cim
Z80all instruction exerciser
&lt;adc,sbc&gt; hl,&lt;bc,de,hl,sp&gt;....  OK
add hl,&lt;bc,de,hl,sp&gt;..........  OK
add ix,&lt;bc,de,ix,sp&gt;..........  OK
add iy,&lt;bc,de,iy,sp&gt;..........  OK
aluop a,nn....................  OK
aluop a,&lt;b,c,d,e,h,l,(hl),a&gt;..  OK
aluop a,&lt;ixh,ixl,iyh,iyl&gt;.....  OK
aluop a,(&lt;ix,iy&gt;+1)...........  OK
bit n,(&lt;ix,iy&gt;+1).............  OK
bit n,&lt;b,c,d,e,h,l,(hl),a&gt;....  OK
cpd&lt;r&gt;........................  OK
cpi&lt;r&gt;........................  OK
&lt;daa,cpl,scf,ccf&gt;.............  OK
&lt;inc,dec&gt; a...................  OK
&lt;inc,dec&gt; b...................  OK
&lt;inc,dec&gt; bc..................  OK
&lt;inc,dec&gt; c...................  OK
&lt;inc,dec&gt; d...................  OK
&lt;inc,dec&gt; de..................  OK
&lt;inc,dec&gt; e...................  OK
&lt;inc,dec&gt; h...................  OK
&lt;inc,dec&gt; hl..................  OK
&lt;inc,dec&gt; ix..................  OK
&lt;inc,dec&gt; iy..................  OK
&lt;inc,dec&gt; l...................  OK
&lt;inc,dec&gt; (hl)................  OK
&lt;inc,dec&gt; sp..................  OK
&lt;inc,dec&gt; (&lt;ix,iy&gt;+1).........  OK
&lt;inc,dec&gt; ixh.................  OK
&lt;inc,dec&gt; ixl.................  OK
&lt;inc,dec&gt; iyh.................  OK
&lt;inc,dec&gt; iyl.................  OK
ld &lt;bc,de&gt;,(nnnn).............  OK
ld hl,(nnnn)..................  OK
ld sp,(nnnn)..................  OK
ld &lt;ix,iy&gt;,(nnnn).............  OK
ld (nnnn),&lt;bc,de&gt;.............  OK
ld (nnnn),hl..................  OK
ld (nnnn),sp..................  OK
ld (nnnn),&lt;ix,iy&gt;.............  OK
ld &lt;bc,de,hl,sp&gt;,nnnn.........  OK
ld &lt;ix,iy&gt;,nnnn...............  OK
ld a,&lt;(bc),(de)&gt;..............  OK
ld &lt;b,c,d,e,h,l,(hl),a&gt;,nn....  OK
ld (&lt;ix,iy&gt;+1),nn.............  OK
ld &lt;b,c,d,e&gt;,(&lt;ix,iy&gt;+1)......  OK
ld &lt;h,l&gt;,(&lt;ix,iy&gt;+1)..........  OK
ld a,(&lt;ix,iy&gt;+1)..............  OK
ld &lt;ixh,ixl,iyh,iyl&gt;,nn.......  OK
ld &lt;bcdehla&gt;,&lt;bcdehla&gt;........  OK
ld &lt;bcdexya&gt;,&lt;bcdexya&gt;........  OK
ld a,(nnnn) / ld (nnnn),a.....  OK
ldd&lt;r&gt; (1)....................  OK
ldd&lt;r&gt; (2)....................  OK
ldi&lt;r&gt; (1)....................  OK
ldi&lt;r&gt; (2)....................  OK
neg...........................  OK
&lt;rrd,rld&gt;.....................  OK
&lt;rlca,rrca,rla,rra&gt;...........  OK
shf/rot (&lt;ix,iy&gt;+1)...........  OK
shf/rot &lt;b,c,d,e,h,l,(hl),a&gt;..  OK
&lt;set,res&gt; n,&lt;bcdehl(hl)a&gt;.....  OK
&lt;set,res&gt; n,(&lt;ix,iy&gt;+1).......  OK
ld (&lt;ix,iy&gt;+1),&lt;b,c,d,e&gt;......  OK
ld (&lt;ix,iy&gt;+1),&lt;h,l&gt;..........  OK
ld (&lt;ix,iy&gt;+1),a..............  OK
ld (&lt;bc,de&gt;),a................  OK
Tests complete
*** FINISHED TEST: roms/test/FDC_tests/zexall.cim
						</code>
					</pre>
				</div>
			</td>
		</tr>
	</table>
</details>


<details>
	<summary>Results (Patrik Rak's version)</summary>
	<table>
		<tr>
			<td align="center" valign="top" colspan="2">
				<a href="https://web.archive.org/web/20221202204406id_/http://zxds.raxoft.cz/taps/misc/zexall2.zip">
				<b>zexall2.tap</b>
				</a><br>
				<img src="docs/images/Z80_Instruction_Set_Exerciser_by_Frank_D_Cringle_in_Patrik_Rak_s_version.png" width="256">
			</td>
		</tr>
	</table>
</details>


### Z80 Test Suite, by Mark Woodmass

This suite [implemented by Mark Woodmass (Woody)](https://worldofspectrum.org/forums/discussion/20345) performs a series of tests to verify the MEMPTR definition documents <sup>_([English](https://zx-pk.ru/attachment.php?attachmentid=2989), [Russian](https://zx-pk.ru/attachment.php?attachmentid=2984))_</sup>, which are spot on, as well as a brief run through several of the DD/FD/CB opcode ranges. The test results in the program are compared against those from a [NEC D780C-1](https://www.cpu-world.com/CPUs/Z80/NEC-D780C-1.html) CPU, but Simon Conway (BadBeard) kindly tested several other Z80 clones, confirming the same results.


<details>
	<summary>Results</summary>
	<table>
		<tr>
			<td align="center" valign="top" colspan="2">
				<a href="https://web.archive.org/web/20130511214919id_/http://homepage.ntlworld.com/mark.woodmass/z80tests.tap">
				<b>z80tests.tap</b>
				</a><br>
				<img src="docs/images/Z80_Test_Suite_by_Mark_Woodmass_01_menu.png" width="256">
			</td>
		</tr>
		<tr>
			<td align="center" valign="top">
				<img src="docs/images/Z80_Test_Suite_by_Mark_Woodmass_02_test1.png">
			</td>
			<td align="center" valign="top">
				<img src="docs/images/Z80_Test_Suite_by_Mark_Woodmass_03_test2.png">
			</td>
		</tr>
	</table>
</details>


### [Zilog Z80 CPU Test Suite](https://github.com/raxoft/z80test), by Patrik Rak

This set of programs is intended to help the emulator authors to reach the desired level of the CPU emulation authenticity. Each of the included programs performs an exhaustive computation using each of the tested Z80 instructions, compares the results with values obtained from a real Sinclair ZX Spectrum 48K with Zilog Z80 CPU, and reports any deviations detected. 
  
Two versions of the test are available. The last v1.2a version includes some tests for different Z80 versions (Zilog, NEC, ST-CMOS). An additional test 'z80ccfscr' was created to show behavior after SCF and CCF. The execution of the test in this emulator shows a [stable pattern](https://github.com/raxoft/z80test/tree/master/img) which at quick glance reveals the Zilog Z80 CPU variant is emulated. 

<details>
	<summary>Results (v1.0)</summary>
	<table>
		<tr>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.0.zip">
				<b>z80full.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v10_full.png">
			</td>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.0.zip">
				<b>z80doc.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v10_doc.png">
			</td>
		</tr>
		<tr>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.0.zip">
				<b>z80flags.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v10_flags.png">
			</td>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.0.zip">
				<b>z80docflags.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v10_docflags.png">
			</td>
		</tr>
		<tr>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.0.zip">
				<b>z80ccf.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v10_ccf.png">
			</td>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.0.zip">
				<b>z80memptr.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v10_memptr.png">
			</td>
		</tr>
	</table>
</details>

<details>
	<summary>Results (v1.2a)</summary>
	<table>
		<tr>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.2a.zip">
				<b>z80full.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v12a_full.png">
			</td>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.2a.zip">
				<b>z80doc.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v12a_doc.png">
			</td>
		</tr>
		<tr>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.2a.zip">
				<b>z80flags.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v12a_flags.png">
			</td>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.2a.zip">
				<b>z80docflags.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v12a_docflags.png">
			</td>
		</tr>
		<tr>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.2a.zip">
				<b>z80ccf.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v12a_ccf.png">
			</td>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.2a.zip">
				<b>z80memptr.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v12a_memptr.png">
			</td>
		</tr>
		<tr>
			<td align="center" valign="top">
				<a href="https://web.archive.org/web/20210401091605id_/http://zxds.raxoft.cz/taps/misc/z80test-1.2a.zip">
				<b>z80ccfscr.tap</b>
				</a><br>
				<img src="docs/images/Zilog_Z80_CPU_Test_Suite_by_Patrik_Rak_v12a_ccfscr.png">
			</td>
		</tr>
	</table>
</details>