package quintessence;

import arc.*;
import arc.util.*;
import mindustry.game.EventType.*;
import mindustry.mod.*;

public class QuintessenceMod extends Mod {

    public QuintessenceMod() {
        Log.info("Quintessence mod constructor loaded.");

        Events.on(ServerLoadEvent.class, event -> {
            String reportPath = System.getProperty("quintessence.report");
            if(reportPath != null && !reportPath.isEmpty()) {
                Log.info("Quintessence: generating report to @", reportPath);
                ContentReport.writeReport(reportPath);
                Core.app.exit();
            }
        });
    }

    @Override
    public void loadContent() {
        Log.info("Quintessence: loading content.");
        QuintessenceItems.load();
        QuintessenceLiquids.load();
        QuintessenceUnits.load();
        quintessence.world.QuintessenceEnvironment.load();
        quintessence.world.QuintessenceBlocks.load();
        quintessence.content.QuintessencePlanets.load();
        quintessence.content.QuintessenceTechTree.load();
    }
}
