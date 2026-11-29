package bitwigmods.mixerhide;

import bitwig.obf.GRp; // the selection of document objects behind a view
import bitwig.obf.bju; // the view's selection object a selection menu opens on
import bml.actions.ActionContext;
import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;
import bml.api.Bml;
import com.bitwig.flt.document.core.master.CmH; // a project
import com.bitwig.flt.document.core.master.GJy; // a group track (also the project's top level)
import com.bitwig.flt.document.core.master.sJU; // a track or group track (channel)

import java.util.ArrayList;
import java.util.List;

/**
 * Hiding and showing tracks in the mixer: the eye button (see MixerHideHooks) and three rows in the track's
 * right-click menu (Framework: Actions and Menus). Both only change "#mixhide" in track comments, outside
 * of Undo (see MixerHideHooks).
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
public final class MixerHideActions implements ActionProvider {
    private static final Bml.Mod MOD = Bml.mod("mixer-hide");

    @Override
    public void declare(Actions actions) {
        actions.action("mixer_hide_hide", "Hide in Mixer")
               .icon("eye_off")
               .in(Menu.selection("track"))
               .menuOnly()
               .visibleWhen(context -> !filter(tracks(context), false).isEmpty())
               .onRun(context -> apply(filter(tracks(context), false), true));
        actions.action("mixer_hide_show", "Show in Mixer")
               .in(Menu.selection("track"))
               .menuOnly()
               .visibleWhen(context -> !filter(tracks(context), true).isEmpty())
               .onRun(context -> apply(filter(tracks(context), true), false));
        actions.action("mixer_hide_show_all", "Show in Mixer: All Hidden Tracks")
               .icon("eye_off")
               .in(Menu.selection("track"))
               .menuOnly()
               .visibleWhen(context -> !filter(allTracks(tracks(context)), true).isEmpty())
               .onRun(context -> apply(filter(allTracks(tracks(context)), true), false));
    }

    /** True while any track of the project is hidden (the eye button then lights up). */
    static boolean anyHidden(GRp selection) {
        if (selection == null) {
            return false;
        }
        List<sJU> all = new ArrayList<>();
        collect(topLevel(selection), all);
        return !filter(all, true).isEmpty();
    }

    static List<sJU> tracks(ActionContext context) {
        return context.selection() instanceof bju view ? tracks(view.unz()) : new ArrayList<>();
    }

    /** The selected tracks that can be hidden (every track except the master). */
    static List<sJU> tracks(GRp selection) {
        List<sJU> tracks = new ArrayList<>();
        if (selection != null) {
            for (Object item : selection.MgQ()) { // the selected objects
                if (item instanceof sJU track && !isMaster(track)) {
                    tracks.add(track);
                }
            }
        }
        return tracks;
    }

    static boolean isMaster(sJU track) {
        GJy top = track.TUb(); // the project's top level
        return top != null && top.np2() == track; // np2: the master track
    }

    /** The click on the eye button. */
    static void eyeClicked(GRp selection) {
        List<sJU> selected = tracks(selection);
        List<sJU> all = new ArrayList<>();
        if (selected.isEmpty() && selection != null) {
            collect(topLevel(selection), all);
        }
        HideRule.Click<sJU> click = HideRule.click(selected, all, track -> HideRule.isHidden(track.wze()));
        apply(click.tracks(), click.hide());
    }

    /** The project's top level: Bitwig's root group, followed upwards in case it is a group inside it. */
    private static Object topLevel(GRp selection) {
        Object root = selection.kys().vNR().GwM();
        if (root instanceof sJU track) {
            while (track.QJW() != null && track.QJW() != track) { // QJW: the group holding the track
                track = track.QJW();
            }
            return track;
        }
        return root;
    }

    /** Every track of the project, reached from any selected one (empty without a selected track). */
    private static List<sJU> allTracks(List<sJU> selected) {
        List<sJU> all = new ArrayList<>();
        if (!selected.isEmpty()) {
            collect(selected.get(0).TUb(), all);
        }
        return all;
    }

    /** Adds the group's tracks and effect tracks, and those of groups inside it. */
    private static void collect(Object group, List<sJU> out) {
        if (!(group instanceof GJy g)) {
            return;
        }
        List<Object> children = new ArrayList<>(g.xDy()); // tracks
        children.addAll(g.iUU());                         // effect tracks
        for (Object child : children) {
            if (child instanceof sJU track) {
                out.add(track);
                collect(track, out);
            }
        }
    }

    private static List<sJU> filter(List<sJU> tracks, boolean hidden) {
        List<sJU> out = new ArrayList<>();
        for (sJU track : tracks) {
            if (HideRule.isHidden(track.wze()) == hidden) { // wze: comment
                out.add(track);
            }
        }
        return out;
    }

    /**
     * Writes the new comments WITHOUT an undo entry (Cmd+Z never hides or shows a track; only the eye and the
     * menu do). The project is marked as changed, so Bitwig asks to save it.
     */
    private static void apply(List<sJU> tracks, boolean hide) {
        if (tracks.isEmpty()) {
            return;
        }
        String name = hide ? "Hide in Mixer" : "Show in Mixer";
        try {
            MixerHideHooks.runWithoutUndo(tracks, () -> {
                for (sJU track : tracks) {
                    String comment = track.wze();
                    track.Heb(hide ? HideRule.withTag(comment) : HideRule.withoutTag(comment)); // comment setter
                }
            });
            CmH project = tracks.get(0).cc_(); // the project
            if (project != null) {
                project.nhI(true); // "is_modified" (not undoable itself)
            }
        } catch (Throwable failure) {
            MOD.log("could not " + name, failure);
        }
    }
}
