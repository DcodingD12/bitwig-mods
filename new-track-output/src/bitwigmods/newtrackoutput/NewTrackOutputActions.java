package bitwigmods.newtrackoutput;

import bitwig.obf.GRp; // the selection of document objects behind a view's selection
import bitwig.obf.bju; // the view's selection object a selection menu opens on
import bml.actions.ActionContext;
import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;
import bml.api.Bml;
import com.bitwig.flt.document.core.master.CmH; // a project
import com.bitwig.flt.document.core.master.GJy; // a group track (also the project's top level)
import com.bitwig.flt.document.core.master.sJU; // a track or group track

import java.util.ArrayList;
import java.util.List;

/**
 * Two rows in the track's right-click menu (Framework: Actions and Menus): "Send New Tracks Here" tags the
 * track with "#newtracks" in its comment (and removes the tag everywhere else), "Stop Sending New Tracks
 * Here" removes it. Each click is one Undo step.
 *
 * Names are Bitwig 6.1.7 (macOS).
 */
public final class NewTrackOutputActions implements ActionProvider {
    private static final Bml.Mod MOD = Bml.mod("new-track-output");

    @Override
    public void declare(Actions actions) {
        actions.action("new_track_output_set", "Send New Tracks Here")
               .in(Menu.selection("track"))
               .menuOnly()
               .visibleWhen(context -> one(context) != null && !OutputRule.isTarget(one(context).wze()))
               .onRun(context -> change(one(context), true));
        actions.action("new_track_output_clear", "Stop Sending New Tracks Here")
               .in(Menu.selection("track"))
               .menuOnly()
               .visibleWhen(context -> one(context) != null && OutputRule.isTarget(one(context).wze()))
               .onRun(context -> change(one(context), false));
    }

    /** The one selected track that can be a target (not the project's master), else null. */
    private static sJU one(ActionContext context) {
        List<sJU> tracks = new ArrayList<>();
        if (context.selection() instanceof bju view) {
            GRp selection = view.unz(); // the selection behind the view
            if (selection != null) {
                for (Object item : selection.MgQ()) { // the selected objects
                    if (item instanceof sJU track) {
                        tracks.add(track);
                    }
                }
            }
        }
        if (tracks.size() != 1) {
            return null;
        }
        sJU track = tracks.get(0);
        GJy top = track.TUb(); // TUb: the project's top-level group
        // Only tracks, groups and effect tracks: never a master track.
        return top != null && Targets.channel(track) != null && Targets.all(top).contains(track) ? track : null;
    }

    private static void change(sJU chosen, boolean set) {
        if (chosen == null) {
            return;
        }
        try {
            CmH project = chosen.cc_();
            GJy top = chosen.TUb();
            project.beI(set ? "Send New Tracks Here" : "Stop Sending New Tracks Here", false); // opens one undo step
            try {
                Targets.setTarget(top, set ? chosen : null);
            } finally {
                project.beI(false); // always closes the undo step
            }
        } catch (Throwable failure) {
            MOD.log("could not change the target for new tracks", failure);
        }
    }
}
