package com.nulltronprime.createmorefluidtanks.blockEntity;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.nulltronprime.createmorefluidtanks.CreateMoreFluidTanks;
import com.nulltronprime.createmorefluidtanks.api.LongFluidTank;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

public final class TankFlowTracker {

    private static final int WINDOW = 20;
    private static final Map<FluidTankBlockEntity, FlowState> STATES =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final class FlowState {
        long pendingIn;
        long pendingOut;
        final long[] inRing = new long[WINDOW];
        final long[] outRing = new long[WINDOW];
        int index;
        int recorded;
        long sumIn;
        long sumOut;
        double inPerSec;
        double outPerSec;
        double sentIn;
        double sentOut;
    }

    private TankFlowTracker() {}

    private static FlowState state(FluidTankBlockEntity be) {
        synchronized (STATES) {
            return STATES.computeIfAbsent(be, key -> new FlowState());
        }
    }

    public static void recordFill(FluidTankBlockEntity be, long amount) {
        if (be == null || amount <= 0)
            return;
        Level level = be.getLevel();
        if (level == null || level.isClientSide || !be.isController())
            return;
        state(be).pendingIn += amount;
    }

    public static void recordDrain(FluidTankBlockEntity be, long amount) {
        if (be == null || amount <= 0)
            return;
        Level level = be.getLevel();
        if (level == null || level.isClientSide || !be.isController())
            return;
        state(be).pendingOut += amount;
    }

    public static void serverTick(FluidTankBlockEntity be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide || !be.isController())
            return;
        FlowState s = state(be);
        long in = s.pendingIn;
        long out = s.pendingOut;
        s.pendingIn = 0;
        s.pendingOut = 0;
        s.sumIn -= s.inRing[s.index];
        s.sumOut -= s.outRing[s.index];
        s.inRing[s.index] = in;
        s.outRing[s.index] = out;
        s.sumIn += in;
        s.sumOut += out;
        s.index = (s.index + 1) % WINDOW;
        if (s.recorded < WINDOW)
            s.recorded++;
        double newIn = s.sumIn * 20.0 / s.recorded;
        double newOut = s.sumOut * 20.0 / s.recorded;
        s.inPerSec = newIn;
        s.outPerSec = newOut;
        if (Math.abs(newIn - s.sentIn) > 0.5 || Math.abs(newOut - s.sentOut) > 0.5) {
            s.sentIn = newIn;
            s.sentOut = newOut;
            be.sendData();
        }
    }

    public static void writeSynced(FluidTankBlockEntity be, CompoundTag tag) {
        if (be == null || !be.isController())
            return;
        FlowState s = state(be);
        tag.putDouble("CmftInPerSec", s.inPerSec);
        tag.putDouble("CmftOutPerSec", s.outPerSec);
    }

    public static void readSynced(FluidTankBlockEntity be, CompoundTag tag) {
        if (be == null || !be.isController())
            return;
        if (!tag.contains("CmftInPerSec"))
            return;
        FlowState s = state(be);
        s.inPerSec = tag.getDouble("CmftInPerSec");
        s.outPerSec = tag.getDouble("CmftOutPerSec");
        s.sentIn = s.inPerSec;
        s.sentOut = s.outPerSec;
    }

    public static double getInPerSec(FluidTankBlockEntity be) {
        return state(be).inPerSec;
    }

    public static double getOutPerSec(FluidTankBlockEntity be) {
        return state(be).outPerSec;
    }

    public static void addTooltipRows(List<Component> tooltip, FluidTankBlockEntity controller) {
        double in = getInPerSec(controller);
        double out = getOutPerSec(controller);
        if (in > 0.05) {
            CreateLang.builder()
                .add(Component.translatable(CreateMoreFluidTanks.MOD_ID + ".tooltip.flow_in", formatFlowRate(in))
                    .withStyle(ChatFormatting.GREEN))
                .forGoggles(tooltip, 1);
        }
        if (out > 0.05) {
            CreateLang.builder()
                .add(Component.translatable(CreateMoreFluidTanks.MOD_ID + ".tooltip.flow_out", formatFlowRate(out))
                    .withStyle(ChatFormatting.RED))
                .forGoggles(tooltip, 1);
        }
        LongFluidTank tank = (LongFluidTank) (Object) controller.getTankInventory();
        long amount = tank.getActualAmount();
        long remaining = tank.getActualCapacity() - amount;
        double net = in - out;
        if (net > 0.05) {
            if (remaining > 0) {
                CreateLang.builder()
                    .add(Component.translatable(CreateMoreFluidTanks.MOD_ID + ".tooltip.time_to_full",
                            formatDuration(remaining / net))
                        .withStyle(ChatFormatting.GRAY))
                    .forGoggles(tooltip, 1);
            }
        } else if (net < -0.05) {
            if (amount > 0) {
                CreateLang.builder()
                    .add(Component.translatable(CreateMoreFluidTanks.MOD_ID + ".tooltip.time_to_empty",
                            formatDuration(amount / -net))
                        .withStyle(ChatFormatting.GRAY))
                    .forGoggles(tooltip, 1);
            }
        } else if (in > 0.05 || out > 0.05) {
            CreateLang.builder()
                .add(Component.translatable(CreateMoreFluidTanks.MOD_ID + ".tooltip.time_to_full_never")
                    .withStyle(ChatFormatting.GRAY))
                .forGoggles(tooltip, 1);
        }
    }

    private static String formatScaled(double value) {
        if (value == 0)
            return "0";
        double abs = Math.abs(value);
        if (abs >= 1)
            return String.format("%,.1f", value);
        int decimals = 0;
        while (abs < 1 && decimals < 12) {
            abs *= 10;
            decimals++;
        }
        return String.format("%,." + decimals + "f", value);
    }

    private static String formatFlowRate(double mbPerSec) {
        double abs = Math.abs(mbPerSec);
        if (abs >= 1_000_000_000.0)
            return formatScaled(mbPerSec / 1_000_000_000.0) + " MB/s";
        if (abs >= 1_000.0)
            return formatScaled(mbPerSec / 1_000.0) + " B/s";
        return formatScaled(mbPerSec) + " mB/s";
    }

    private static String formatDuration(double seconds) {
        final double minute = 60;
        final double hour = minute * 60;
        final double day = hour * 24;
        final double week = day * 7;
        final double month = day * 30;
        final double year = day * 365;
        final double decade = year * 10;
        final double century = year * 100;
        final double eon = year * 1_000_000_000.0;
        double remaining = Math.max(0, seconds);
        StringBuilder result = new StringBuilder();

        long eons = (long) Math.floor(remaining / eon);
        remaining -= eons * eon;
        appendDurationUnit(result, eons, "eon");

        long centuries = (long) Math.floor(remaining / century);
        remaining -= centuries * century;
        appendDurationUnit(result, centuries, "cent");

        long decades = (long) Math.floor(remaining / decade);
        remaining -= decades * decade;
        appendDurationUnit(result, decades, "dec");

        long years = (long) Math.floor(remaining / year);
        remaining -= years * year;
        appendDurationUnit(result, years, "y");

        long months = (long) Math.floor(remaining / month);
        remaining -= months * month;
        appendDurationUnit(result, months, "mo");

        long weeks = (long) Math.floor(remaining / week);
        remaining -= weeks * week;
        appendDurationUnit(result, weeks, "wk");

        long days = (long) Math.floor(remaining / day);
        remaining -= days * day;
        appendDurationUnit(result, days, "d");

        long hours = (long) Math.floor(remaining / hour);
        remaining -= hours * hour;
        appendDurationUnit(result, hours, "h");

        long minutes = (long) Math.floor(remaining / minute);
        remaining -= minutes * minute;
        appendDurationUnit(result, minutes, "m");

        long secondsPart = (long) Math.floor(remaining);
        appendDurationUnit(result, secondsPart, "s");

        return result.length() == 0 ? "0s" : result.toString();
    }

    private static void appendDurationUnit(StringBuilder result, long value, String suffix) {
        if (value <= 0)
            return;
        if (result.length() > 0)
            result.append(' ');
        result.append(value).append(suffix);
    }
}
