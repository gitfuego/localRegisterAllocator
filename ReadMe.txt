Bottom-up register allocator made in Java by Firas Khansa (fk299).

The source code file reads the input, and then initializes an array to hold 
virtual register labels in the slots for the physical registers. Additionally, 
the memory locations of these spilled values are contained in a hashmap. Methods 
are included to load register values from memory, spill a register when full, 
and modify the instruction set based on the input parameter k, for the number 
of physical registers available.

To run:
1. Compile alloc.java (javac alloc.java)
2. Run with the number of physical registers k, along with the input and output files:
    java alloc k input.i output.i