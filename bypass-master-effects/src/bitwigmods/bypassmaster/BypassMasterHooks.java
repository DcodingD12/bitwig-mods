package bitwigmods.bypassmaster;

import bitwig.obf.Arq;   // a render task (export, bounce)
import bitwig.obf.EF1;   // a device's on/off switch
import bitwig.obf.PiT;   // a track
import bitwig.obf.cKJ;   // the "Export Audio" window
import bitwig.obf.dAW;   // a labelled checkbox
import bitwig.obf.dXL;   // a box of widgets
import bitwig.obf.dZl;   // a fixed gap in a box
import bitwig.obf.lKW;   // the "Exporting audio" task
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.This;
import com.bitwig.flt.document.core.master.CmH;        // a project
import com.bitwig.flt.document.core.master.GJy;        // a group track (also the project's top level)
import com.bitwig.flt.document.core.master.device.sgH; // a device

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * "Bypass master effects" in the Export Audio window.
 *
 * Flow: the window gets a checkbox; pressing OK notes whether it is ticked; when an export task starts, the
 * master's devices that are on are switched off; when the task ends (finished, failed or cancelled: all go
 * through Arq.beI(boolean, String)), exactly those devices are switched on again.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
public final class BypassMasterHooks {
    private static final Bml.Mod MOD = Bml.mod("bypass-master-effects");
    private static final String LABEL = "Bypass master effects";
    private static final String UNDO_NAME = "Bypass Master Effects";

    /** The export window being built on this thread. */
    private static final ThreadLocal<cKJ> BUILDING = new ThreadLocal<>();
    /** Every export window's checkbox. */
    private static final Map<cKJ, dAW> OPTIONS = Collections.synchronizedMap(new WeakHashMap<>());
    /** The checkbox's state when OK was pressed, until Bitwig gets the export request. */
    private static volatile boolean wanted;
    /** Whether the current export request asked for the bypass (holds for all of its tasks). */
    private static volatile boolean active;
    /** Per running export: the switches this mod turned off. */
    private static final Map<Arq, List<EF1>> SWITCHED_OFF = Collections.synchronizedMap(new WeakHashMap<>());

    private BypassMasterHooks() {
    }

    @Hook(id = "export-window-build", target = cKJ.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/bMt;)V", at = At.ENTRY)
    public static void windowBuild(@This cKJ window) {
        BUILDING.set(window);
    }

    // The window's 4th fixed gap (box.sCA) closes the options column, below its last checkbox. Our checkbox goes
    // right before it, so it sits in the column like the others (also below "Stem Export: Bus FX"'s option).
    @Hook(id = "export-window-option", target = cKJ.class,
            method = "Gef(Lcom/bitwig/flt/document/core/iface/bMt;)V", at = At.REPLACE_CALL,
            callOwner = dXL.class, call = "sCA(J)LdZl;", occurrence = 4)
    public static dZl addOption(dXL options, long gap) {
        cKJ window = BUILDING.get();
        BUILDING.remove();
        if (window != null) {
            try {
                dAW option = dAW.PJ3(LABEL);
                options.IvP(option);
                OPTIONS.put(window, option);
            } catch (Throwable t) {
                MOD.log("could not add the export option", t);
            }
        }
        return options.sCA(gap); // Bitwig's own
    }

    // The window's last step before it asks Bitwig to export these tracks into these files.
    @Hook(id = "export-confirmed", target = cKJ.class,
            method = "beI(Ljava/util/List;[Ljava/lang/String;)V", at = At.ENTRY)
    public static void exportConfirmed(@This cKJ window) {
        try {
            dAW option = OPTIONS.get(window);
            wanted = option != null && option.mm2(); // mm2: is ticked
        } catch (Throwable t) {
            wanted = false;
            MOD.log("could not read the export option", t);
        }
    }

    // One export request (Bitwig creates and starts the task here): take over what the window asked for.
    @Hook(id = "export-request", target = CmH.class,
            method = "Gef(Ljava/util/List;[Ljava/lang/String;ZZLzN;ZLXuP;ZLcEF;ZLT2r;DDLvT;Lyvd;ZZI)V", at = At.ENTRY)
    public static void exportRequested() {
        active = wanted;
        wanted = false;
    }

    // Every render task starts here. ENTRY, because "Stem Export: Bus FX" replaces the call that starts the task;
    // its one-task-per-stem exports are export tasks too, so each of them gets the bypass.
    @Hook(id = "export-start", target = Arq.class, method = "Gef(Lrll;)V", at = At.ENTRY)
    public static void taskStarts(@This Arq task) {
        if (active && task instanceof lKW) { // an audio export, not a bounce
            switchOff(task);
        }
    }

    // Every end of a render task (finished, failed, cancelled) comes through here.
    @Hook(id = "export-end", target = Arq.class, method = "beI(ZLjava/lang/String;)V", at = At.BEFORE_RETURN)
    public static void exportEnded(@This Arq task) {
        switchOn(task);
    }

    private static void switchOff(Arq task) {
        List<EF1> off = new ArrayList<>();
        try {
            CmH project = task.Anf();
            GJy top = project.svk(); // the project's top level
            if (!(top.np2() instanceof PiT master)) {
                MOD.log("no master track found, the export runs with all devices", new IllegalStateException());
                return;
            }
            SWITCHED_OFF.put(task, off); // filled below, so a failure halfway is still undone at the end
            project.beI(UNDO_NAME, false);
            try {
                for (Object item : master.YQe().IvP()) { // the master's device chain
                    if (item instanceof sgH device) {
                        EF1 power = device.GAx(); // its on/off switch
                        if (power.dvk()) {
                            power.Gef(false);
                            off.add(power);
                        }
                    }
                }
            } finally {
                project.beI(false); // closes the undo step
            }
            MOD.log("switched off " + off.size() + " master device(s) for the export");
        } catch (Throwable t) {
            MOD.log("could not switch off the master devices", t);
        }
    }

    private static void switchOn(Arq task) {
        List<EF1> off = SWITCHED_OFF.remove(task);
        if (off == null || off.isEmpty()) {
            return;
        }
        try {
            CmH project = task.Anf();
            project.beI(UNDO_NAME, false);
            try {
                for (EF1 power : off) {
                    power.Gef(true);
                }
            } finally {
                project.beI(false);
            }
            MOD.log("switched " + off.size() + " master device(s) on again");
        } catch (Throwable t) {
            MOD.log("COULD NOT switch the master devices on again, please check them", t);
        }
    }
}
