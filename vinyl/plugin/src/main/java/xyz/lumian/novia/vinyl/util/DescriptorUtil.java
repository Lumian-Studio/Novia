package xyz.lumian.novia.vinyl.util;

import xyz.lumian.novia.vinyl.descriptor.CodeDescriptor;

import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;



//**********************************************************************************************************************
public class DescriptorUtil
{
    //******************************************************************************************************************
    public static String getPathName(final ClassDesc desc)
    {
        final String descriptor = desc.descriptorString();
        return (descriptor.substring(1, (descriptor.length() - 1)) + ".class");
    }
    
    public static ClassDesc createDescriptorFromPath(final String path)
    {
        final String adjusted = path
            .replace('\\', '/')
            .replace(".class", "");
        return ClassDesc.ofDescriptor('L' + adjusted + ';');
    }
    
    //==================================================================================================================
    public static boolean doesInvokeDescriptor(final InvokeInstruction instruction, final CodeDescriptor toCheck,
                                               final Opcode opcode)
    {
        return (
            instruction.opcode() == opcode
            && instruction.owner().asSymbol().equals(toCheck.getOwner())
            && instruction.name().equalsString(toCheck.getSymbol().name())
        );
    }
    
    public static boolean doesStaticInvokeDescriptor(final InvokeInstruction instruction, final CodeDescriptor toCheck)
    {
        return DescriptorUtil.doesInvokeDescriptor(instruction, toCheck, Opcode.INVOKESTATIC);
    }
    
    public static boolean doesVirtualInvokeDescriptor(final InvokeInstruction instruction, final CodeDescriptor toCheck)
    {
        return DescriptorUtil.doesInvokeDescriptor(instruction, toCheck, Opcode.INVOKEVIRTUAL);
    }
    
    public static boolean doesSpecialInvokeDescriptor(final InvokeInstruction instruction, final CodeDescriptor toCheck)
    {
        return DescriptorUtil.doesInvokeDescriptor(instruction, toCheck, Opcode.INVOKESPECIAL);
    }
    
    public static boolean doesInterfaceInvokeDescriptor(final InvokeInstruction instruction,
                                                        final CodeDescriptor toCheck)
    {
        return DescriptorUtil.doesInvokeDescriptor(instruction, toCheck, Opcode.INVOKEINTERFACE);
    }
    
    //==================================================================================================================
    public static boolean doesAccessFieldDescriptor(final FieldInstruction instruction, final CodeDescriptor toCheck,
                                                    final Opcode opcode)
    {
        return (
            instruction.opcode() == opcode
            && instruction.owner().asSymbol().equals(toCheck.getOwner())
            && instruction.name().equalsString(toCheck.getSymbol().name())
            && instruction.typeSymbol().equals(toCheck.getSymbol().adapterType())
        );
    }
    
    public static boolean doesStaticPutFieldDescriptor(final FieldInstruction instruction, final CodeDescriptor toCheck)
    {
        return DescriptorUtil.doesAccessFieldDescriptor(instruction, toCheck, Opcode.PUTSTATIC);
    }
    
    public static boolean doesStaticGetFieldDescriptor(final FieldInstruction instruction, final CodeDescriptor toCheck)
    {
        return DescriptorUtil.doesAccessFieldDescriptor(instruction, toCheck, Opcode.GETSTATIC);
    }
    
    public static boolean doesPutFieldDescriptor(final FieldInstruction instruction, final CodeDescriptor toCheck)
    {
        return DescriptorUtil.doesAccessFieldDescriptor(instruction, toCheck, Opcode.PUTFIELD);
    }
    
    public static boolean doesGetFieldDescriptor(final FieldInstruction instruction, final CodeDescriptor toCheck)
    {
        return DescriptorUtil.doesAccessFieldDescriptor(instruction, toCheck, Opcode.GETFIELD);
    }
}
