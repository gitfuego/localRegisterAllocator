import java.io.*;
import java.util.*;

public class alloc {
  private String spillRegister;
  private Map<String, Integer> virtualToMemory = new HashMap<>();
  private int spillOffset = 0;
  private String[] physicalToVirtual;
  private List<String> ilocInstructions = new ArrayList<>();
  private List<String> allocatedCode = new ArrayList<>();

  public alloc(int numRegisters) {
    this.spillRegister = "r" + (numRegisters - 1);
    this.physicalToVirtual = new String[numRegisters - 1];

    Arrays.fill(physicalToVirtual, null);
  }

  public static void main(String[] args) {
    int k = Integer.parseInt(args[0]);
    String inputFile = args[1];
    String outputFile = args[2];

    alloc allocator = new alloc(k);
    allocator.ilocInstructions = readILOCFile(inputFile);
    allocator.allocateRegisters(allocator.ilocInstructions);
    writeILOCFile(outputFile, allocator.allocatedCode);
  }

  public static List<String> readILOCFile(String fileName) {
    List<String> lines = new ArrayList<>();
    try (Scanner myReader = new Scanner(new File(fileName))) {
      while (myReader.hasNextLine()) {
        lines.add(myReader.nextLine().trim());
      }
    } catch (FileNotFoundException e) {
      System.err.println("Error: File \"" + fileName + "\" not found.");
      e.printStackTrace();
    }
    return lines;
  }

  public static void writeILOCFile(String fileName, List<String> lines) {
    try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
      for (String line : lines) {
        writer.write(line);
        writer.newLine();
      }
      System.out.println("Successfully written to file: \"" + fileName + "\".");
    } catch (IOException e) {
      System.err.println("Error writing to file \"" + fileName + "\".");
      e.printStackTrace();
    }
  }

  public void allocateRegisters(List<String> ilocInstructions) {
    for (int i = 0; i < ilocInstructions.size(); i++) {
      String instruction = ilocInstructions.get(i);
      if (!instruction.contains("=>")) {
        allocatedCode.add(instruction);
      } else {
        List<String> modifiedInstruction = new ArrayList<String>();
        String[] instructions = instruction.split("=>");
        String[] parts1 = instructions[0].trim().split("\\s+");
        String[] parts2 = instructions[1].trim().split("\\s+");

        for (int j = 0; j < parts1.length; j++) {
          if (parts1[j].startsWith("r") && !parts1[j].equals("rshift")) {
            boolean comma = parts1[j].contains(",");
            String cleanedVirtualReg = parts1[j].replace(",", "");
            String physicalReg = getPhysicalSourceReg(cleanedVirtualReg, i);
            parts1[j] = physicalReg + (comma ? "," : "");
          }
          modifiedInstruction.add(parts1[j]);
        }

        modifiedInstruction.add("=>");

        for (int j = 0; j < parts2.length; j++) {
          if (parts2[j].startsWith("r")) {
            parts2[j] = parts1[0].equals("store") ? getPhysicalSourceReg(parts2[j], i) : getPhysicalTargetReg(parts2[j], i);
          }
          modifiedInstruction.add(parts2[j]);
        }
        allocatedCode.add(String.join(" ", modifiedInstruction));
      }
    }
  }

  public String getPhysicalSourceReg(String virtualReg, int line) {
    int index = Arrays.asList(physicalToVirtual).indexOf(virtualReg);
    if (index != -1) {
      return "r" + index;
    } else {
      int regToSpill = getRegToSpill(line);
      insertSpillCode(regToSpill);
      loadFromMemory(virtualReg, regToSpill);
      physicalToVirtual[regToSpill] = virtualReg;
      return "r" + regToSpill;
    }
  }

  public String getPhysicalTargetReg(String virtualReg, int ilocLine) {
    int i = Arrays.asList(physicalToVirtual).indexOf(virtualReg);
    if (i != -1) {
      return "r" + i;
    }

    for (int j = 0; j < physicalToVirtual.length; j++) {
      if (physicalToVirtual[j] == null) {
        physicalToVirtual[j] = virtualReg;
        return "r" + j;
      }
    }

    int regToSpill = getRegToSpill(ilocLine);
    insertSpillCode(regToSpill);
    
    physicalToVirtual[regToSpill] = virtualReg;
    
    return "r" + regToSpill;
  }

  public int getRegToSpill(int ilocLine) {
    int regToSpill = 2;
    int maxDistance = -1;

    for (int i = 0; i < physicalToVirtual.length; i++) {
      String virtualReg = physicalToVirtual[i];
      int lastUse = ilocInstructions.size();

      for (int j = ilocLine; j < ilocInstructions.size(); j++) {
        if (ilocInstructions.get(j).contains(virtualReg)) {
          lastUse = j;
          break;
        }
      }

      if (lastUse > maxDistance) {
        maxDistance = lastUse;
        regToSpill = i;
      }
    }
    
    return regToSpill;
  }

  private void insertSpillCode(int regToSpill) {
    int memLocation = virtualToMemory.computeIfAbsent(physicalToVirtual[regToSpill], k -> {
      int offset = spillOffset;
      spillOffset += 4;
      return offset;
    });

    String memoryLocationLoad = "loadI " + memLocation + " => " + spillRegister;
    String spillInstruction = "store " + "r" + regToSpill  + " => " + spillRegister;
    
    allocatedCode.add(memoryLocationLoad);
    allocatedCode.add(spillInstruction);
  }

  private void loadFromMemory(String virtualReg, int regSpilled) {
    int memLocation = virtualToMemory.get(virtualReg);
  

    String loadMemLocation = "loadI " + memLocation + " => " + spillRegister;
    String loadValue = "load " + spillRegister + " => " + "r" + regSpilled; 

    allocatedCode.add(loadMemLocation);
    allocatedCode.add(loadValue);
    
  }

}