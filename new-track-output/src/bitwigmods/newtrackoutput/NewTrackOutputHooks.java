package bitwigmods.newtrackoutput;

import bitwig.obf.PiT; // a track (its audio channel)
import bitwig.obf.aZJ; // the arranger
import bitwig.obf.bBY; // the empty "add track" area of a track list (mixer and arranger)
import bitwig.obf.bju; // the selection object a track's right-click menu opens on
import bitwig.obf.bnG; // builds a track's right-click menu
import bitwig.obf.dLy; // a menu row
import bitwig.obf.dMd; // a menu row for a Bitwig action
import bitwig.obf.dMt; // a menu
import bitwig.obf.dom; // a Bitwig action
import bitwig.obf.Eoh; // optional last argument of Bitwig's track moves (unused)
import bitwig.obf.dwF; // a widget
import bitwig.obf.yHf; // an output destination
import bml.api.Arg;
import bml.api.At;
import bml.api.Bml;
import bml.api.Hook;
import bml.api.Return;
import bml.api.This;
import com.bitwig.flt.document.core.master.GJy; // a group track (also the project's top level)
import com.bitwig.flt.document.core.master.sJU; // a track or group track

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/**
 * New tracks: Bitwig's two track factories (both hooked) mark the track they just made as "fresh": copies,
 * moved tracks and tracks loaded with a project never come from there. When a fresh track has been put into
 * the project's top level, its output is set to the tagged track - inside the undo step that creates it.
 *
 * With a Pre-Master, "Add Effect Track" and "Add Group Track" send the new channel to it too, and new effect
 * tracks are put in front of it.
 *
 * "Add Pre-Master" is a row in the three menus with Bitwig's "Add ... Track" rows. The start of each method
 * notes where the project is; the call that adds "Add Effect Track" (in the empty area: "Add Group Track",
 * because the former mod Listen Bus replaced the other call there) adds ours after it.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
public final class NewTrackOutputHooks {
    private static final Bml.Mod MOD = Bml.mod("new-track-output");
    private static final Map<PiT, Boolean> FRESH = Collections.synchronizedMap(new WeakHashMap<>());
    /** Tracks that were part of a project once (moving them is no arrival). */
    private static final Map<PiT, Boolean> KNOWN = new WeakHashMap<>();
    private static final Map<GJy, Boolean> KNOWN_PROJECTS = new WeakHashMap<>();
    /** Tracks that are being put in and were not known: copies, pastes, imports (a dropped audio file). */
    private static final Map<PiT, Boolean> ARRIVING = Collections.synchronizedMap(new WeakHashMap<>());
    private static final String ADD_ROW = "beI(LdwF;Ldom;)LdMd;";
    /** The project of the menu being built on this thread (any object of Bitwig's project view). */
    private static final ThreadLocal<Supplier<Object>> PROJECT = new ThreadLocal<>();
    private static volatile boolean reported;

    private NewTrackOutputHooks() {
    }

    @Hook(id = "new-track-made", target = GJy.class, method = "Gef(LfV;)LPiT;", at = At.WRAP_RETURN)
    public static PiT made(@Return PiT track) {
        return remember(track);
    }

    @Hook(id = "new-track-made-attached", target = GJy.class, method = "sCA(LfV;)LPiT;",
            at = At.WRAP_RETURN)
    public static PiT madeAttached(@Return PiT track) {
        return remember(track);
    }

    private static PiT remember(PiT track) {
        if (track != null) {
            FRESH.put(track, Boolean.TRUE);
        }
        return track;
    }

    /** Before a track goes in: the first time per project, note every track that is already there. */
    @Hook(id = "new-track-arriving", target = GJy.class,
            method = "beI(Lcom/bitwig/flt/document/core/master/sJU;I)V", at = At.ENTRY)
    public static void arriving(@This GJy group, @Arg(0) sJU track) {
        try {
            GJy top = group.TUb(); // TUb: the project's top-level group
            if (top == null) {
                return;
            }
            synchronized (KNOWN) {
                if (KNOWN_PROJECTS.put(top, Boolean.TRUE) == null) {
                    for (sJU existing : Targets.all(top)) {
                        know(existing);
                    }
                }
                if (track instanceof PiT channel && KNOWN.put(channel, Boolean.TRUE) == null) {
                    ARRIVING.put(channel, Boolean.TRUE); // never seen in this project: a copy or an import
                }
                know(track); // what is inside a group that comes in is not an arrival either
            }
        } catch (Throwable failure) {
            report(failure);
        }
    }

    private static void know(sJU track) {
        if (track instanceof PiT channel) {
            KNOWN.put(channel, Boolean.TRUE);
        }
        if (track instanceof GJy group) {
            for (Object child : group.xDy()) { // the group's tracks
                if (child instanceof sJU inner) {
                    know(inner);
                }
            }
        }
    }

    @Hook(id = "new-track-inserted", target = GJy.class,
            method = "beI(Lcom/bitwig/flt/document/core/master/sJU;I)V", at = At.BEFORE_RETURN)
    public static void inserted(@This GJy group, @Arg(0) sJU track) {
        try {
            if (!(track instanceof PiT channel)) {
                return;
            }
            boolean fresh = FRESH.remove(channel) != null;
            boolean arrived = ARRIVING.remove(channel) != null;
            if (!fresh && !arrived) {
                return;
            }
            if (!fresh && !isLinked(channel)) {
                // A track from another project (a dropped file): Bitwig has just cleared its output and links it
                // to the project's own one a moment later. We wait for that.
                LaterRedirect.add(channel, NewTrackOutputHooks::isLinked, later -> {
                    try {
                        redirect(later, false);
                    } catch (Throwable failure) {
                        report(failure);
                    }
                });
                return;
            }
            redirect(channel, fresh);
        } catch (Throwable failure) {
            report(failure);
        }
    }

    /** The track has an output of this project (not none, not one that still belongs to another project). */
    private static boolean isLinked(PiT channel) {
        yHf output = channel.kWU().mEL(); // kWU: output chooser, mEL: current output
        return output != null && (output.fm_() == null || output.fm_() == channel.cc_()); // fm_: its project
    }

    /** Sends a new top-level track to the target if the rules say so. */
    private static void redirect(PiT channel, boolean fresh) {
        GJy top = channel.TUb(); // TUb: the project's top-level group
        sJU target = top == null ? null : Targets.tagged(top);
        PiT destination = target == null ? null : Targets.channel(target);
        PiT master = top == null ? null : top.smz(); // the project's master track
        yHf output = channel.kWU().mEL(); // mEL: current output
        boolean toMaster = master != null && output == master.xx(); // xx: the channel as an output
        boolean topLevel = top != null && channel.QJW() == top; // QJW: the group holding the track
        if (!OutputRule.redirect(OutputRule.arrives(fresh, false, toMaster), topLevel,
                destination != null, target == channel)) {
            if (!fresh && destination != null && topLevel) {
                MOD.log("a copied or imported track keeps its output ("
                        + (output == null ? "none" : !isLinked(channel) ? "foreign" : toMaster ? "master" : "other") + ")");
            }
            return;
        }
        MOD.log((fresh ? "new track" : "copied or imported track") + (Targets.send(channel, destination)
                ? " sent to the tagged track"
                : ": the output could not be set"));
    }

    // ---- new effect and group tracks with a Pre-Master ----

    @Hook(id = "effect-track-before-premaster", target = GJy.class, method = "beI(ILEoh;)V",
            at = At.REPLACE_CALL, callOwner = GJy.class, call = "beI(LPiT;I)V", occurrence = 1)
    public static void insertEffect(GJy top, PiT track, int index) {
        PiT premaster = null;
        int position = index;
        try {
            premaster = Targets.premaster(top);
            position = OutputRule.effectIndex(index, Targets.premasterIndex(top));
        } catch (Throwable failure) {
            report(failure);
        }
        top.beI(track, position); // Bitwig's own
        toPremaster(top, track, premaster);
    }

    @Hook(id = "group-track-to-premaster", target = GJy.class, method = "Gef(ILEoh;)V",
            at = At.REPLACE_CALL, callOwner = GJy.class,
            call = "beI(Lcom/bitwig/flt/document/core/master/sJU;I)V", occurrence = 1)
    public static void insertGroup(GJy parent, sJU group, int index) {
        insertGroupToPremaster(parent, group, index);
    }

    /** "Group Tracks" (selected tracks into a new group): the new group goes to the Pre-Master as well. */
    @Hook(id = "grouping-group-to-premaster", target = GJy.class, method = "PJ3(Ljava/util/List;)V",
            at = At.REPLACE_CALL, callOwner = GJy.class,
            call = "beI(Lcom/bitwig/flt/document/core/master/sJU;I)V", occurrence = 1)
    public static void insertGrouping(GJy parent, sJU group, int index) {
        insertGroupToPremaster(parent, group, index);
    }

    /** "Group Tracks": what is put into the new group is sent to the group's master (Bitwig keeps its outputs). */
    @Hook(id = "grouping-tracks-to-group-master", target = GJy.class, method = "PJ3(Ljava/util/List;)V",
            at = At.REPLACE_CALL, callOwner = GJy.class, call = "MgQ(Ljava/util/List;IZLEoh;)V", occurrence = 1)
    public static void moveIntoGroup(GJy group, List<?> tracks, int index, boolean flag, Eoh extra) {
        group.MgQ(tracks, index, flag, extra); // Bitwig's own
        try {
            PiT master = Targets.channel(group); // the group's master
            if (master == null) {
                return;
            }
            for (Object track : tracks) {
                PiT channel = track instanceof sJU member ? Targets.channel(member) : null;
                if (channel != null && channel != master && !Targets.send(channel, master)) {
                    MOD.log("a grouped track could not be sent to the group's master");
                }
            }
        } catch (Throwable failure) {
            report(failure);
        }
    }

    private static void insertGroupToPremaster(GJy parent, sJU group, int index) {
        parent.beI(group, index); // Bitwig's own
        try {
            if (parent == parent.TUb()) {
                toPremaster(parent, Targets.channel(group), Targets.premaster(parent));
            } else { // a group inside a group: its output is the master of the group above
                PiT inner = Targets.channel(group);
                PiT outer = Targets.channel(parent);
                if (inner != null && outer != null && inner != outer && !Targets.send(inner, outer)) {
                    MOD.log("a new inner group could not be sent to the group above");
                }
            }
        } catch (Throwable failure) {
            report(failure);
        }
    }

    private static void toPremaster(GJy top, PiT channel, PiT premaster) {
        try {
            if (channel != null && premaster != null && channel != premaster
                    && !Targets.send(channel, premaster)) {
                MOD.log("a new track could not be sent to the Pre-Master");
            }
        } catch (Throwable failure) {
            report(failure);
        }
    }

    // ---- the "Add Pre-Master" menu row ----

    @Hook(id = "arranger-menu-project", target = aZJ.class, method = "beI(LdMt;DDLeqw;)V", at = At.ENTRY)
    public static void arrangerMenu(@This aZJ arranger) {
        PROJECT.set(() -> arranger.vlg().kys().vNR().GwM()); // vlg: its selection
    }

    @Hook(id = "arranger-menu-row", target = aZJ.class, method = "beI(LdMt;DDLeqw;)V", at = At.REPLACE_CALL,
            callOwner = dMt.class, call = ADD_ROW, occurrence = 3)
    public static dMd arrangerRow(dMt menu, dwF owner, dom action) {
        return addAfter(menu, owner, action);
    }

    @Hook(id = "add-area-menu-project", target = bBY.class, method = "beI(LdMt;DDLeqw;)V", at = At.ENTRY)
    public static void addAreaMenu(@This bBY area) {
        PROJECT.set(() -> area.QDQ().sSO().vNR().GwM()); // QDQ: the track list, sSO: its project view
    }

    @Hook(id = "add-area-menu-row", target = bBY.class, method = "beI(LdMt;DDLeqw;)V", at = At.REPLACE_CALL,
            callOwner = dMt.class, call = ADD_ROW, occurrence = 5)
    public static dMd addAreaRow(dMt menu, dwF owner, dom action) {
        return addAfter(menu, owner, action);
    }

    @Hook(id = "track-menu-project", target = bnG.class, method = "beI(LdMt;LdwF;Lbju;LyAn;)V", at = At.ENTRY)
    public static void trackMenu(@Arg(2) bju selection) {
        PROJECT.set(() -> selection.unz().kys().vNR().GwM());
    }

    @Hook(id = "track-menu-row", target = bnG.class, method = "beI(LdMt;LdwF;Lbju;LyAn;)V", at = At.REPLACE_CALL,
            callOwner = dMt.class, call = ADD_ROW, occurrence = 3)
    public static dMd trackRow(dMt menu, dwF owner, dom action) {
        return addAfter(menu, owner, action);
    }

    /** Adds Bitwig's own row, then ours (not when there is a Pre-Master already). */
    private static dMd addAfter(dMt menu, dwF owner, dom action) {
        dMd row = menu.beI(owner, action); // Bitwig's own
        Supplier<Object> project = PROJECT.get();
        PROJECT.remove();
        try {
            GJy top = project != null && project.get() instanceof sJU track ? track.TUb() : null;
            if (top != null && Targets.premaster(top) == null) {
                dLy ours = menu.beI("Add Pre-Master", (Runnable) () -> addPremaster(top));
            }
        } catch (Throwable failure) {
            report(failure);
        }
        return row;
    }

    private static void addPremaster(GJy top) {
        try {
            MOD.log(PreMaster.add(top));
        } catch (Throwable failure) {
            MOD.log("could not add the Pre-Master", failure);
        }
    }

    private static void report(Throwable failure) {
        if (!reported) {
            reported = true;
            MOD.log("problem in the mod", failure);
        }
    }
}
