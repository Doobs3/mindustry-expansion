package quintessence;

import arc.files.*;
import arc.util.*;
import arc.util.serialization.*;
import mindustry.*;
import mindustry.ctype.*;

public final class ContentReport {
    private ContentReport() {
    }

    public static void writeReport(String path) {
        try {
            Jval root = Jval.newObject();
            root.put("mod", "quintessence");
            root.put("version", "0.1.0");

            Jval items = Jval.newArray();
            Vars.content.items().each(item -> {
                if(isModContent(item)) {
                    Jval obj = Jval.newObject();
                    obj.put("name", item.name);
                    items.add(obj);
                }
            });
            root.put("items", items);

            Jval blocks = Jval.newArray();
            Jval macromodules = Jval.newArray();
            Vars.content.blocks().each(block -> {
                if(isModContent(block)) {
                    Jval obj = Jval.newObject();
                    obj.put("name", block.name);
                    if(block instanceof quintessence.world.blocks.payload.MacromoduleBlock) {
                        macromodules.add(obj);
                        return;
                    }
                    if(block.isFloor() && block.asFloor().wallOre) {
                        obj.put("wallOre", true);
                    }
                    if((block instanceof mindustry.world.blocks.environment.Floor && !(block instanceof mindustry.world.blocks.environment.OreBlock))
                        || block instanceof mindustry.world.blocks.environment.StaticWall) {
                        obj.put("variants", block.variants);
                    }
                    if("quintessence-coal-generator".equals(block.name)) {
                        boolean hasRequiredLiquid = block.findConsumer(
                            c -> c instanceof mindustry.world.consumers.ConsumeLiquidBase && !c.optional
                        ) != null;
                        obj.put("hasRequiredLiquidConsumer", hasRequiredLiquid);
                    }
                    blocks.add(obj);
                }
            });
            root.put("blocks", blocks);
            root.put("macromodules", macromodules);

            Jval units = Jval.newArray();
            Vars.content.units().each(unit -> {
                if(isModContent(unit)) {
                    Jval obj = Jval.newObject();
                    obj.put("name", unit.name);
                    units.add(obj);
                }
            });
            root.put("units", units);

            Jval liquids = Jval.newArray();
            Vars.content.liquids().each(liquid -> {
                if(isModContent(liquid)) {
                    Jval obj = Jval.newObject();
                    obj.put("name", liquid.name);
                    liquids.add(obj);
                }
            });
            root.put("liquids", liquids);

            Jval planets = Jval.newArray();
            Vars.content.planets().each(planet -> {
                if(isModContent(planet)) {
                    Jval obj = Jval.newObject();
                    obj.put("name", planet.name);
                    obj.put("startSector", planet.startSector);
                    obj.put("accessible", planet.accessible);
                    obj.put("sectorCount", planet.sectors != null ? planet.sectors.size : 0);
                    obj.put("radius", planet.radius);
                    obj.put("atmosphereRadOut", planet.atmosphereRadOut);
                    obj.put("orbitRadius", planet.orbitRadius);
                    obj.put("orbitTime", planet.orbitTime);
                    boolean overlapsSibling = false;
                    if(planet.parent != null && planet.parent.children != null) {
                        for(var sibling : planet.parent.children) {
                            if(sibling == planet) continue;
                            float minDist = planet.radius + sibling.radius;
                            if(Math.abs(planet.orbitRadius - sibling.orbitRadius) < minDist) {
                                overlapsSibling = true;
                                break;
                            }
                        }
                    }
                    obj.put("overlapsSibling", overlapsSibling);
                    obj.put("generator", planet.generator != null ? planet.generator.getClass().getSimpleName() : "none");
                    obj.put("defaultCore", planet.defaultCore != null ? planet.defaultCore.name : "none");
                    obj.put("hasTechTree", planet.techTree != null);
                    if(planet.techTree != null) {
                        Jval techNodes = Jval.newArray();
                        planet.techTree.each(node -> {
                            if(node.content != null && node.content.name != null) {
                                techNodes.add(node.content.name);
                            }
                        });
                        obj.put("techNodes", techNodes);
                        obj.put("techNodeCount", techNodes.asArray().size);
                    }
                    planets.add(obj);
                }
            });
            root.put("planets", planets);

            Fi.get(path).writeString(root.toString(Jval.Jformat.formatted));
            Log.info("Content report successfully written to @", path);
        } catch(Throwable t) {
            Log.err("Failed to write content report to " + path, t);
        }
    }

    public static boolean isModContent(UnlockableContent content) {
        return (content.minfo != null && content.minfo.mod != null && "quintessence".equals(content.minfo.mod.name))
            || (content.name != null && content.name.startsWith("quintessence-"));
    }
}
