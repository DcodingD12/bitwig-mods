package bitwigmods.masterstrip;

import bml.actions.ActionProvider;
import bml.actions.Actions;
import bml.actions.Menu;

/**
 * Makes Framework: Actions and Menus serve the button's icon to Bitwig's icon loader: it does so for the icon
 * of every action a mod declares, under "bml-mod-icons/&lt;mod&gt;/&lt;resource&gt;.svg". The action itself can't be
 * reached: it is menu-only (no shortcut, not in the Commander) and its menu row is never shown. The strip is
 * switched by the button in the bottom bar only.
 */
public final class MasterStripIcon implements ActionProvider {
    @Override
    public void declare(Actions actions) {
        actions.action("master_strip_icon", "Master Track")
               .icon("master_strip")
               .in(Menu.selection("track"))
               .menuOnly()
               .visibleWhen(context -> false)
               .onRun(context -> { });
    }
}
