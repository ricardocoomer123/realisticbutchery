import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.imageio.ImageIO;

/**
 * Generates high-detail 128x128 GeckoLib UV-atlas textures and 32x32 shaded
 * item/block/effect textures for RealisticButchery using only Java 21 stdlib.
 */
public final class GenerateTextures {
    private GenerateTextures() {
    }

    public static void main(String[] args) throws IOException {
        Path root = args.length > 0
                ? Paths.get(args[0])
                : Paths.get("src/main/resources/assets/realisticbutchery/textures");

        // Remove legacy cutting-board & 16x16 textures
        for (String legacy : new String[]{
                "entity/chicken_feathered.png",
                "entity/chicken_half_plucked.png",
                "entity/chicken_meat_cut.png",
                "entity/chicken_head.png",
                "entity/chicken_beak.png",
                "entity/chicken_comb.png",
                "entity/chicken_feather_tuft.png",
                "entity/butcher_knife_blade.png",
                "entity/butcher_knife_handle.png",
                "block/cutting_board_geo.png",
                "block/cutting_board_top.png",
                "block/cutting_board_side.png",
                "block/cutting_board_iron.png",
                "item/butcher_knife_geo.png"
        }) {
            Files.deleteIfExists(root.resolve(legacy));
        }

        // 1. 128x128 GeckoLib UV Atlases (Chicken 0..5, Pig, Cow 0..5, Sheep 0..5, Knife)
        generateChickenCarcassGeoAtlas(root.resolve("entity/chicken_carcass.png"), 0);
        for (int stage = 0; stage <= 5; stage++) {
            generateChickenCarcassGeoAtlas(root.resolve("entity/chicken_carcass_" + stage + ".png"), stage);
        }
        generatePigCarcassGeoAtlas(root.resolve("entity/pig_carcass.png"));
        generateCowCarcassGeoAtlas(root.resolve("entity/cow_carcass.png"), 0);
        for (int stage = 0; stage <= 5; stage++) {
            generateCowCarcassGeoAtlas(root.resolve("entity/cow_carcass_" + stage + ".png"), stage);
        }
        generateSheepCarcassGeoAtlas(root.resolve("entity/sheep_carcass.png"), 0);
        for (int stage = 0; stage <= 5; stage++) {
            generateSheepCarcassGeoAtlas(root.resolve("entity/sheep_carcass_" + stage + ".png"), stage);
        }
        generateButcherKnifeGeoAtlas(root.resolve("item/butcher_knife.png"));

        // 2. 32x32 Item Textures (Chicken 10 + Pig 8 + Cow 8 + Sheep 8 = 34)
        generateDeadChickenCarcassItem(root.resolve("item/dead_chicken_carcass.png"));
        generatePluckedChickenItem(root.resolve("item/plucked_chicken.png"));
        generateChickenHeadItem(root.resolve("item/chicken_head.png"));
        generateChickenWingItem(root.resolve("item/raw_chicken_wing.png"), false);
        generateChickenLegItem(root.resolve("item/raw_chicken_leg.png"), false);
        generateChickenBreastItem(root.resolve("item/raw_chicken_breast.png"), false);
        generateChickenWingItem(root.resolve("item/cooked_chicken_wing.png"), true);
        generateChickenLegItem(root.resolve("item/cooked_chicken_leg.png"), true);
        generateChickenBreastItem(root.resolve("item/cooked_chicken_breast.png"), true);
        generateWholeRoastChickenItem(root.resolve("item/whole_roast_chicken.png"));

        // Pig items
        generateDeadPigCarcassItem(root.resolve("item/dead_pig_carcass.png"));
        generatePigHeadItem(root.resolve("item/pig_head.png"));
        generatePorkCutItem(root.resolve("item/raw_pork_shoulder.png"), false, 0);
        generatePorkCutItem(root.resolve("item/raw_pork_ham.png"), false, 1);
        generatePorkCutItem(root.resolve("item/raw_pork_loin.png"), false, 2);
        generateRibsCutItem(root.resolve("item/raw_pork_ribs.png"), false, false);
        generatePorkCutItem(root.resolve("item/cooked_pork_shoulder.png"), true, 0);
        generatePorkCutItem(root.resolve("item/cooked_pork_ham.png"), true, 1);
        generatePorkCutItem(root.resolve("item/cooked_pork_loin.png"), true, 2);
        generateRibsCutItem(root.resolve("item/cooked_pork_ribs.png"), true, false);

        // Cow items
        generateDeadCowCarcassItem(root.resolve("item/dead_cow_carcass.png"));
        generateCowHeadItem(root.resolve("item/cow_head.png"));
        generateBeefCutItem(root.resolve("item/raw_beef_chuck.png"), false, 0);
        generateBeefCutItem(root.resolve("item/raw_beef_shank.png"), false, 1);
        generateBeefCutItem(root.resolve("item/raw_beef_ribeye.png"), false, 2);
        generateRibsCutItem(root.resolve("item/raw_beef_ribs.png"), false, true);
        generateBeefCutItem(root.resolve("item/cooked_beef_chuck.png"), true, 0);
        generateBeefCutItem(root.resolve("item/cooked_beef_shank.png"), true, 1);
        generateBeefCutItem(root.resolve("item/cooked_beef_ribeye.png"), true, 2);
        generateRibsCutItem(root.resolve("item/cooked_beef_ribs.png"), true, true);

        // Sheep items
        generateDeadSheepCarcassItem(root.resolve("item/dead_sheep_carcass.png"));
        generateSheepHeadItem(root.resolve("item/sheep_head.png"));
        generateLambCutItem(root.resolve("item/raw_lamb_shoulder.png"), false, 0);
        generateLambCutItem(root.resolve("item/raw_lamb_leg.png"), false, 1);
        generateLambCutItem(root.resolve("item/raw_lamb_rack.png"), false, 2);
        generateLambCutItem(root.resolve("item/cooked_lamb_shoulder.png"), true, 0);
        generateLambCutItem(root.resolve("item/cooked_lamb_leg.png"), true, 1);
        generateLambCutItem(root.resolve("item/cooked_lamb_rack.png"), true, 2);

        // 3. 32x32 Roast Block & Campfire Entity Textures
        generateRoastPlatter32(root.resolve("block/roast_platter.png"));
        generateRoastCrust32(root.resolve("block/roast_chicken_crust.png"));
        generateRoastInside32(root.resolve("block/roast_chicken_inside.png"));

        generateCampfireSkin32(root.resolve("entity/chicken_skin_raw.png"), 0);
        generateCampfireSkin32(root.resolve("entity/chicken_skin_searing.png"), 1);
        generateCampfireSkin32(root.resolve("entity/chicken_skin_roasted.png"), 2);
        generateCampfireLeg32(root.resolve("entity/chicken_leg.png"));

        // 4. Effect & Particle Textures
        generateCutGuide32(root.resolve("effect/cut_guide.png"));
        generatePartHighlight32(root.resolve("effect/part_highlight.png"));
        generateSlashTrail32(root.resolve("effect/slash_trail.png"));
        generateBladeBlood32(root.resolve("effect/blade_blood.png"));
        generateBloodPool64(root.resolve("effect/blood_pool.png"));
        generateOrganTissue64(root.resolve("effect/organ_tissue.png"));
        generateFeatherSpeck16(root.resolve("effect/feather_speck.png"));
        generateFloatingFeather32(root.resolve("particle/floating_feather.png"));
        for (int v = 0; v < 4; v++) {
            generateBloodDroplet32(root.resolve("particle/blood_droplet_" + v + ".png"), v);
        }
        for (int v = 0; v < 2; v++) {
            generateBloodMist32(root.resolve("particle/blood_mist_" + v + ".png"), v);
        }

        System.out.println("Generated high-resolution 128x128 & 32x32 RealisticButchery textures in " + root.toAbsolutePath());
    }

    // -------------------------------------------------------------------------
    // 128x128 GeckoLib Anatomical Chicken Carcass UV Atlas
    // Regions:
    //   [0..64,   0..32]  : Contoured feathered chicken dorsal plumage
    //   [64..128, 0..32]  : Contoured raw plucked breast/keel skin shading
    //   [0..32,   32..64] : Layered white chicken plumage
    //   [32..64,  32..64] : Raw pale chicken skin with muscle/pore shading
    //   [64..96,  32..64] : Deep crimson meat cross-section + bone marrow center
    //   [96..128, 32..64] : Chicken head plumage with closed dark eyes
    //   [0..32,   64..96] : Raw drumstick & scaly golden chicken foot
    //   [32..64,  64..96] : Fluffy multi-layered white feather tuft (alpha cutout)
    //   [96..112, 64..80] : Shaded golden beak
    //   [112..128,64..80] : Shaded crimson comb & wattle
    // -------------------------------------------------------------------------
    private static void generateChickenCarcassGeoAtlas(Path path, int pluckStage) throws IOException {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);

        // [0..64, 0..32] Crisp vanilla white dorsal plumage progressively revealing goosebump skin
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                int bx = x / 4;
                int by = y / 4;
                double patchRoll = ((hash(bx * 13, by * 19) & 255) / 255.0);
                boolean revealSkin = pluckStage >= 5 || (pluckStage > 0 && patchRoll < (pluckStage / 5.0) * 0.92);
                if (revealSkin) {
                    double ridgeDist = Math.abs(x - 31.5) / 32.0;
                    int shade = (int) ((1.0 - ridgeDist) * 10 - ridgeDist * 14);
                    img.setRGB(x, y, sampleGoosebumpSkin(x, y, shade));
                } else {
                    int h = hash(bx * 7, by * 11) & 15;
                    int c;
                    if (y < 5 || y >= 27 || x < 4 || x >= 60) {
                        c = (h < 6) ? 0xFFC6C6C6 : 0xFFD3D3D3;
                    } else if (h < 3) {
                        c = 0xFFD3D3D3;
                    } else if (h < 10) {
                        c = 0xFFE2E2E2;
                    } else {
                        c = 0xFFFFFFFF;
                    }
                    img.setRGB(x, y, c);
                }
            }
        }

        // [64..128, 0..32] Contoured raw plucked chicken skin with keel seam & goosebump follicles
        for (int y = 0; y < 32; y++) {
            for (int x = 64; x < 128; x++) {
                int lx = x - 64;
                double keelDist = Math.abs(lx - 31.5);
                int contour = (int) (Math.cos((keelDist / 32.0) * Math.PI * 0.5) * 8) - 4;
                if (keelDist < 1.8 && y >= 4 && y <= 27) {
                    img.setRGB(x, y, shift(0xFFE29486, contour));
                } else {
                    img.setRGB(x, y, sampleGoosebumpSkin(lx, y, contour));
                }
            }
        }

        // [0..32, 32..64] Vanilla side & wing white plumage progressively revealing goosebump skin
        for (int y = 32; y < 64; y++) {
            for (int x = 0; x < 32; x++) {
                int lx = x;
                int ly = y - 32;
                int bx = lx / 4;
                int by = ly / 4;
                double patchRoll = ((hash(bx * 17, by * 23) & 255) / 255.0);
                boolean revealSkin = pluckStage >= 5 || (pluckStage > 0 && patchRoll < (pluckStage / 5.0) * 0.90);
                if (revealSkin) {
                    img.setRGB(x, y, sampleGoosebumpSkin(lx, ly, -2));
                } else {
                    int h = hash(bx * 5, by * 9) & 7;
                    int c;
                    if (ly < 6) {
                        c = (h < 2) ? 0xFFE2E2E2 : 0xFFFFFFFF;
                    } else if (ly < 18) {
                        c = (h == 0) ? 0xFFD3D3D3 : (h < 5 ? 0xFFE2E2E2 : 0xFFFFFFFF);
                    } else if (ly < 26) {
                        c = (h < 3) ? 0xFFC6C6C6 : (h < 7 ? 0xFFD3D3D3 : 0xFFE2E2E2);
                    } else {
                        c = (h < 5) ? 0xFFC6C6C6 : 0xFFD3D3D3;
                    }
                    img.setRGB(x, y, c);
                }
            }
        }

        // [32..64, 32..64] Raw pale chicken skin with muscle/goosebump follicle shading
        for (int y = 32; y < 64; y++) {
            for (int x = 32; x < 64; x++) {
                int lx = x - 32;
                int ly = y - 32;
                img.setRGB(x, y, sampleGoosebumpSkin(lx, ly, 0));
            }
        }

        // [64..96, 32..64] Deep graphic meat cross-section + ivory periosteum & marrow center
        fillStumpCrossSection(img);

        // [96..128, 32..64] Exact vanilla Minecraft chicken 4x6 front face (eyes + chin behind wattle)
        for (int y = 32; y < 64; y++) {
            for (int x = 96; x < 128; x++) {
                int lx = x - 96;
                int ly = y - 32;
                int col = (lx * 4) / 32;
                int row = (ly * 6) / 32;
                int c = switch (row) {
                    case 0 -> 0xFFFFFFFF;
                    case 1 -> (col == 0 || col == 3) ? 0xFF000000 : 0xFFE2E2E2;
                    case 2, 3 -> 0xFFE2E2E2;
                    case 4 -> (col == 1 || col == 2) ? 0xFFFF0000 : 0xFFD3D3D3;
                    default -> (col == 1 || col == 2) ? 0xFFFF0000 : 0xFFC6C6C6;
                };
                img.setRGB(x, y, c);
            }
        }

        // [96..128, 80..112] Crisp vanilla Minecraft head sides/top/back plumage
        for (int y = 80; y < 112; y++) {
            for (int x = 96; x < 128; x++) {
                int lx = x - 96;
                int ly = y - 80;
                int row = (ly * 6) / 32;
                int col = (lx * 4) / 32;
                int h = hash(col * 7, row * 13) & 3;
                int c;
                if (row <= 1) {
                    c = (h == 0 && row == 1) ? 0xFFE2E2E2 : 0xFFFFFFFF;
                } else if (row <= 3) {
                    c = (h == 0) ? 0xFFD3D3D3 : (h == 3 ? 0xFFFFFFFF : 0xFFE2E2E2);
                } else {
                    c = (row == 5 && h == 0) ? 0xFFC6C6C6 : 0xFFD3D3D3;
                }
                img.setRGB(x, y, c);
            }
        }

        // [0..32, 64..96] Raw drumstick (top) & vanilla pale-yellow chicken leg/foot (bottom [0..32, 80..96])
        for (int y = 64; y < 96; y++) {
            for (int x = 0; x < 32; x++) {
                int lx = x;
                int ly = y - 64;
                int c;
                if (ly < 16) {
                    int h = hash(lx * 3, ly * 5) & 7;
                    c = (h == 0) ? 0xFFD98776 : (h < 5 ? 0xFFEDA898 : 0xFFF6C4B6);
                } else {
                    int bx = lx / 4;
                    int by = (ly - 16) / 2;
                    int h = hash(bx * 5, by * 7) & 3;
                    if (by % 3 == 2) {
                        c = (h == 0) ? 0xFFD3AE5A : 0xFFE0BB69;
                    } else {
                        c = (h == 0) ? 0xFFE1CC62 : 0xFFFCE570;
                    }
                }
                img.setRGB(x, y, c);
            }
        }

        // [32..64, 64..96] Fluffy vanilla-white feather tuft (alpha cutout)
        for (int y = 64; y < 96; y++) {
            for (int x = 32; x < 64; x++) {
                int lx = x - 32;
                int ly = y - 64;
                double dx = (lx - 15.5) / 11.5;
                double dy = (ly - 13.0) / 11.0;
                double r = Math.hypot(dx, dy);
                boolean inQuill = Math.abs(lx - 15.5) < 1.8 && ly >= 22 && ly <= 29;
                if (inQuill) {
                    img.setRGB(x, y, (Math.abs(lx - 15.5) < 0.9) ? 0xFFC6C6C6 : 0xFF9A9A9A);
                } else if (r < 0.98) {
                    int c;
                    if (r > 0.85) c = 0xB8C6C6C6;
                    else if (r > 0.65) c = 0xFFE2E2E2;
                    else c = ((hash(lx / 2, ly / 2) & 3) == 0) ? 0xFFEFEFEF : 0xFFFFFFFF;
                    img.setRGB(x, y, c);
                } else {
                    img.setRGB(x, y, 0x00000000);
                }
            }
        }

        // [64..96, 64..96] Semi-transparent crimson blood/meat stain splatter decal
        for (int y = 64; y < 96; y++) {
            for (int x = 64; x < 96; x++) {
                int lx = x - 64;
                int ly = y - 64;
                double d1 = Math.hypot(lx - 15.0, ly - 15.0);
                double d2 = Math.hypot(lx - 21.0, ly - 11.0);
                double d3 = Math.hypot(lx - 10.0, ly - 20.0);
                double d4 = Math.hypot(lx - 23.0, ly - 22.0);
                double noise = (hash(lx * 7, ly * 11) & 7) * 0.35;
                if (d1 < 8.0 + noise || d2 < 4.5 + noise * 0.5 || d3 < 4.0 + noise * 0.5 || d4 < 2.6) {
                    int alpha = (d1 < 5.5) ? 0xC8 : 0x96;
                    int rgb = (d1 < 4.5) ? 0x6E1014 : 0x96181E;
                    img.setRGB(x, y, (alpha << 24) | rgb);
                } else {
                    img.setRGB(x, y, 0x00000000);
                }
            }
        }

        // [96..112, 64..80] Vanilla shaded ochre beak
        for (int y = 64; y < 80; y++) {
            for (int x = 96; x < 112; x++) {
                int ly = y - 64;
                int c = (ly >= 9) ? 0xFF967234 : 0xFFC19343;
                img.setRGB(x, y, c);
            }
        }

        // [112..128, 64..80] Vanilla red wattle (red_thing)
        for (int y = 64; y < 80; y++) {
            for (int x = 112; x < 128; x++) {
                int ly = y - 64;
                int c = (ly >= 11) ? 0xFFD60000 : 0xFFFF0000;
                img.setRGB(x, y, c);
            }
        }

        // [0..64, 96..128] Partially plucked patchy plumage + raw skin
        for (int y = 96; y < 128; y++) {
            for (int x = 0; x < 64; x++) {
                int patch = hash((x / 2) * 11, (y / 2) * 17) % 10;
                int c = (patch < 5)
                        ? shift(0xFFF2B6A6, ((hash(x, y) & 3) - 1) * 5)
                        : shift(0xFFF3EDE3, ((hash(x, y) & 3) - 1) * 5);
                img.setRGB(x, y, c);
            }
        }

        fillThoracicAndBoneRegions(img);
        save(path, img);
    }

    // -------------------------------------------------------------------------
    // 128x128 GeckoLib Butcher Knife UV Atlas
    //   [0..64,  0..64] : Forged dark-steel cleaver blade + metallic bevel edge
    //   [64..128,0..64] : Dark walnut handle + iron bolster + brass rivets
    // -------------------------------------------------------------------------
    private static void generateButcherKnifeGeoAtlas(Path path) throws IOException {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);

        // [0..64, 0..64] Steel cleaver blade
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int c;
                if (y >= 54) {
                    // Gleaming honed cutting bevel
                    c = (y >= 61) ? 0xFFF7FAFD : (y >= 57 ? 0xFFE1E8F0 : 0xFFB8C4D1);
                } else if (y <= 4) {
                    // Heavy forged spine
                    c = shift(0xFF3E4552, ((hash(x, y) & 3) - 1) * 4);
                } else {
                    // Hammered forged steel face
                    int forge = (((hash((x / 3) * 5, (y / 3) * 7) & 7) - 3) * 4)
                            + ((hash(x, y) & 3) - 1) * 2;
                    c = shift(0xFF778191, forge);
                }
                // Hanging hole near top-front corner
                double hd = Math.hypot(x - 52.0, y - 13.0);
                if (hd < 3.4) {
                    c = (hd < 2.2) ? 0x00000000 : 0xFF282D36;
                }
                img.setRGB(x, y, c);
            }
        }

        // [64..128, 0..64] Dark walnut handle + bolster + brass rivets
        for (int y = 0; y < 64; y++) {
            for (int x = 64; x < 128; x++) {
                int lx = x - 64;
                int c;
                if (lx < 10) {
                    // Brushed steel bolster collar
                    c = shift(0xFF6B7482, ((y % 4 == 0) ? 10 : -4));
                } else {
                    int wood = (int) (Math.sin(y * 0.45 + (hash(lx, y) & 3) * 0.2) * 8)
                            + ((hash(lx, y) & 3) - 1) * 3;
                    c = shift(0xFF5B371E, wood);
                    if (y <= 2) c = shift(c, 16);
                    if (y >= 61) c = shift(c, -20);
                    // Three gleaming brass rivets
                    if (Math.hypot(lx - 20.0, y - 32.0) < 4.0
                            || Math.hypot(lx - 37.0, y - 32.0) < 4.0
                            || Math.hypot(lx - 54.0, y - 32.0) < 4.0) {
                        c = (Math.hypot(lx - 20.0, y - 32.0) < 2.2
                                || Math.hypot(lx - 37.0, y - 32.0) < 2.2
                                || Math.hypot(lx - 54.0, y - 32.0) < 2.2)
                                ? 0xFFF3CA68 : 0xFFB8872C;
                    }
                }
                img.setRGB(x, y, c);
            }
        }

        save(path, img);
    }

    // -------------------------------------------------------------------------
    // 32x32 Item Textures
    // -------------------------------------------------------------------------
    private static void generateDeadChickenCarcassItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                // Plump feathered torso
                if (inEllipse(x, y, 16.5, 14.5, 9.5, 7.2)) {
                    int shade = (int) ((15.0 - y) * 2.2) + ((hash(x, y) & 3) - 1) * 4;
                    img.setRGB(x, y, shift(0xFFEBE3D5, shade));
                }
                // Folded wing highlight
                if (inEllipse(x, y, 17.5, 15.0, 5.2, 3.6)) {
                    img.setRGB(x, y, shift(0xFFF6F1E8, ((hash(x, y) & 3) - 1) * 3));
                }
                // Head hanging down-left
                if (inEllipse(x, y, 8.5, 19.5, 4.0, 4.2)) {
                    img.setRGB(x, y, shift(0xFFF2ECE2, ((hash(x, y) & 3) - 1) * 3));
                }
                // Comb + wattle
                if (inEllipse(x, y, 6.2, 22.8, 2.2, 1.8) || inEllipse(x, y, 10.8, 22.8, 1.5, 1.4)) {
                    img.setRGB(x, y, 0xFFCC3030);
                }
                // Beak
                if (inEllipse(x, y, 7.5, 24.5, 1.8, 1.4)) {
                    img.setRGB(x, y, 0xFFE8A42B);
                }
                // Closed eye
                if (x >= 7 && x <= 9 && y == 19) {
                    img.setRGB(x, y, 0xFF261E1B);
                }
                // Tucked yellow-orange legs
                if ((x >= 22 && x <= 26 && y >= 18 && y <= 22) && ((x + y) % 2 == 0 || y <= 20)) {
                    img.setRGB(x, y, 0xFFD98E26);
                }
            }
        }
        save(path, outline(img, 0xFF2B2420));
    }

    private static void generatePluckedChickenItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (inEllipse(x, y, 16.0, 15.5, 9.2, 7.4)) {
                    int shade = (int) ((15.5 - y) * 2.4) + ((hash(x, y) & 3) - 1) * 4;
                    img.setRGB(x, y, shift(0xFFEEAA99, shade));
                }
                if (inEllipse(x, y, 15.5, 13.8, 5.2, 3.8)) {
                    img.setRGB(x, y, 0xFFFAD3C7);
                }
                // Tucked drumsticks & bone tips
                if (inEllipse(x, y, 11.0, 21.5, 3.0, 2.5) || inEllipse(x, y, 21.0, 21.5, 3.0, 2.5)) {
                    img.setRGB(x, y, 0xFFE49583);
                }
                if (inEllipse(x, y, 10.5, 24.2, 1.4, 1.4) || inEllipse(x, y, 21.5, 24.2, 1.4, 1.4)) {
                    img.setRGB(x, y, 0xFFF2ECE1);
                }
            }
        }
        save(path, outline(img, 0xFF5D322A));
    }

    private static void generateChickenHeadItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (inEllipse(x, y, 13.5, 7.0, 4.5, 2.8)) {
                    img.setRGB(x, y, 0xFFCF2E30); // comb
                }
                if (inEllipse(x, y, 14.0, 14.5, 6.2, 6.0)) {
                    img.setRGB(x, y, shift(0xFFF3EDE4, (int) ((14 - y) * 1.8)));
                }
                if (inEllipse(x, y, 22.0, 15.5, 4.2, 2.2)) {
                    img.setRGB(x, y, y > 15 ? 0xFFC9841A : 0xFFF3B435); // beak
                }
                if (inEllipse(x, y, 17.2, 19.5, 2.2, 2.4)) {
                    img.setRGB(x, y, 0xFFCC2C2E); // wattle
                }
                if (x >= 13 && x <= 16 && y == 13) {
                    img.setRGB(x, y, 0xFF231D1A); // closed eye
                }
                if (y >= 20 && y <= 23 && x >= 11 && x <= 17) {
                    img.setRGB(x, y, (x >= 12 && x <= 16 && y >= 21) ? 0xFFC7464A : 0xFFDFD5C7); // neck cut
                }
            }
        }
        save(path, outline(img, 0xFF2A211E));
    }

    private static void generateChickenWingItem(Path path, boolean cooked) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int base = cooked ? 0xFFC7782F : 0xFFEEAA9A;
        int hi = cooked ? 0xFFE8A458 : 0xFFFAD4C9;
        int dark = cooked ? 0xFF844113 : 0xFFC97664;
        int outlineCol = cooked ? 0xFF47240E : 0xFF5E332B;

        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double d1 = pointToSegDist(x, y, 7.5, 19.5, 16.5, 10.5);
                double d2 = pointToSegDist(x, y, 16.5, 10.5, 23.5, 18.5);
                if (d1 < 4.2 || d2 < 3.5) {
                    int c = (y < 14) ? hi : (y > 18 ? dark : shift(base, ((hash(x, y) & 3) - 1) * 6));
                    img.setRGB(x, y, c);
                }
                if (inEllipse(x, y, 23.5, 20.5, 1.8, 1.8)) {
                    img.setRGB(x, y, 0xFFF2ECE1);
                }
            }
        }
        save(path, outline(img, outlineCol));
    }

    private static void generateChickenLegItem(Path path, boolean cooked) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int base = cooked ? 0xFFC5762D : 0xFFEDA695;
        int hi = cooked ? 0xFFE8A256 : 0xFFFAD3C7;
        int dark = cooked ? 0xFF813F12 : 0xFFC57260;
        int outlineCol = cooked ? 0xFF47240E : 0xFF5E332B;

        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                // Bone handle bottom-left
                if (pointToSegDist(x, y, 5.5, 26.5, 14.0, 18.0) < 1.8
                        || inEllipse(x, y, 5.0, 26.5, 2.2, 2.2)) {
                    img.setRGB(x, y, 0xFFF1EADF);
                }
                // Plump drumstick top-right
                if (inEllipse(x, y, 19.0, 12.5, 7.0, 6.2)) {
                    int c = (x + y < 29) ? hi : ((x + y > 35) ? dark : shift(base, ((hash(x, y) & 3) - 1) * 6));
                    img.setRGB(x, y, c);
                }
            }
        }
        save(path, outline(img, outlineCol));
    }

    private static void generateChickenBreastItem(Path path, boolean cooked) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int base = cooked ? 0xFFC97B33 : 0xFFF0ACA0;
        int hi = cooked ? 0xFFEAA65C : 0xFFFBD7CD;
        int dark = cooked ? 0xFF834012 : 0xFFC97565;
        int outlineCol = cooked ? 0xFF47240E : 0xFF63352D;

        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (inEllipse(x, y, 16.0, 15.5, 10.0, 6.8) || inEllipse(x, y, 12.0, 17.5, 6.2, 4.5)) {
                    int c;
                    if (cooked && (x + y) % 6 == 0 && y > 11 && y < 20) {
                        c = 0xFF6B320D; // grill sear stripe
                    } else if (!cooked && Math.abs(x - y) < 2 && x > 10 && x < 21) {
                        c = 0xFFF9E0D9; // raw marbling highlight
                    } else {
                        c = (y < 13) ? hi : (y > 18 ? dark : shift(base, ((hash(x, y) & 3) - 1) * 5));
                    }
                    img.setRGB(x, y, c);
                }
            }
        }
        save(path, outline(img, outlineCol));
    }

    private static void generateWholeRoastChickenItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                // Stoneware platter underneath
                if (inEllipse(x, y, 16.0, 21.5, 12.5, 4.2)) {
                    img.setRGB(x, y, (y > 22) ? 0xFF47362C : 0xFF7B6151);
                }
                // Crispy golden roast body
                if (inEllipse(x, y, 16.0, 14.5, 8.8, 6.4)) {
                    int c = (y < 12) ? 0xFFE6A052 : (y > 17 ? 0xFF864214 : shift(0xFFC8782F, ((hash(x, y) & 3) - 1) * 7));
                    if ((x == 13 && y == 12) || (x == 19 && y == 14) || (x == 16 && y == 11)) {
                        c = 0xFF597A2B; // herb garnish
                    }
                    img.setRGB(x, y, c);
                }
                // Drumsticks + white bone tips
                if (inEllipse(x, y, 22.5, 16.5, 3.0, 2.2)) {
                    img.setRGB(x, y, 0xFFB86320);
                }
                if (inEllipse(x, y, 25.5, 15.5, 1.5, 1.5)) {
                    img.setRGB(x, y, 0xFFEDE2CE);
                }
            }
        }
        save(path, outline(img, 0xFF332117));
    }

    // -------------------------------------------------------------------------
    // 32x32 Block, Campfire & Effect Textures
    // -------------------------------------------------------------------------
    private static void generateRoastPlatter32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                boolean rim = x <= 1 || y <= 1 || x >= 30 || y >= 30;
                boolean inner = x == 2 || y == 2 || x == 29 || y == 29;
                int base = rim ? 0xFF47352B : (inner ? 0xFF7B6050 : 0xFF5E483C);
                img.setRGB(x, y, shift(base, ((hash(x, y) & 3) - 1) * 4));
            }
        }
        save(path, img);
    }

    private static void generateRoastCrust32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int h = hash(x * 7, y * 11) & 15;
                int c = (h < 3) ? 0xFF8C4415 : (h < 7 ? 0xFFB86322 : (h < 13 ? 0xFFD07C30 : 0xFFE39E52));
                if ((x == 8 && y == 10) || (x == 22 && y == 18) || (x == 14 && y == 24)) {
                    c = 0xFF597A2B;
                }
                img.setRGB(x, y, c);
            }
        }
        save(path, img);
    }

    private static void generateRoastInside32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (x <= 1 || y <= 1 || x >= 30 || y >= 30) {
                    img.setRGB(x, y, 0xFF9A4D18);
                } else {
                    int h = hash(x * 5, y * 9) & 7;
                    int c = (h < 2) ? 0xFFE2D3BE : (h < 5 ? 0xFFF2E6D5 : 0xFFFAF2E6);
                    img.setRGB(x, y, c);
                }
            }
        }
        save(path, img);
    }

    private static void generateCampfireSkin32(Path path, int stage) throws IOException {
        if (stage == 2) {
            generateRoastCrust32(path);
            return;
        }
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int h = hash(x * 5, y * 9) & 15;
                int c;
                if (stage == 0) {
                    c = (h == 0) ? 0xFFE19382 : (h < 6 ? 0xFFECA898 : (h < 13 ? 0xFFF3B9A9 : 0xFFF8CFC3));
                } else {
                    c = (h < 3) ? 0xFFC57D4D : (h < 8 ? 0xFFDC945E : (h < 13 ? 0xFFE8AE75 : 0xFFF3C690));
                }
                img.setRGB(x, y, c);
            }
        }
        save(path, img);
    }

    private static void generateCampfireLeg32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int c = (y < 18)
                        ? shift(0xFFECA695, ((hash(x, y) & 3) - 1) * 6)
                        : shift(0xFFE39E2B, (y % 3 == 0 ? -12 : 6));
                img.setRGB(x, y, c);
            }
        }
        save(path, img);
    }

    private static void generateCutGuide32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                // Soft vertical beam + glowing curved blade-arc highlight near bottom/middle
                float nx = (x - 15.5F) / 15.5F;
                float ny = (y - 15.5F) / 15.5F;
                float edgeFade = Math.max(0.0F, 1.0F - nx * nx) * Math.max(0.0F, 1.0F - ny * ny);
                float arcDist = Math.abs(ny - (0.35F * nx * nx - 0.15F));
                float arcGlow = Math.max(0.0F, 1.0F - arcDist * 4.5F);
                float alphaF = Math.min(1.0F, edgeFade * 0.42F + arcGlow * 0.58F);
                int alpha = Math.round(alphaF * 255.0F);
                int r = 255;
                int g = Math.round(135 + arcGlow * 105);
                int b = Math.round(70 + arcGlow * 150);
                img.setRGB(x, y, (alpha << 24) | (r << 16) | (g << 8) | b);
            }
        }
        save(path, img);
    }

    private static void generatePartHighlight32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, y, 0xFFFFFFFF);
            }
        }
        save(path, img);
    }

    private static void generateSlashTrail32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                float nx = (x - 15.5F) / 15.5F;
                float ny = (y - 15.5F) / 15.5F;
                float crescent = Math.abs(ny - (0.38F * nx * nx - 0.22F));
                float endFade = Math.max(0.0F, 1.0F - (float) Math.pow(Math.abs(nx), 2.4D));
                float thickness = 0.22F * endFade + 0.04F;
                float intensity = Math.max(0.0F, 1.0F - crescent / Math.max(0.05F, thickness));
                float alphaF = Math.min(1.0F, intensity * endFade);
                int alpha = Math.round(alphaF * 255.0F);
                int r = 255;
                int g = Math.round(45 + intensity * 205);
                int b = Math.round(45 + intensity * 205);
                img.setRGB(x, y, (alpha << 24) | (r << 16) | (g << 8) | b);
            }
        }
        save(path, img);
    }

    private static int sampleGoosebumpSkin(int x, int y, int contourDelta) {
        int gx = Math.floorMod(x, 4);
        int gy = Math.floorMod(y, 4);
        boolean activeFollicle = (hash((x / 4) * 7, (y / 4) * 11) & 3) != 0;
        boolean muscleCrease = ((x + y) % 11 == 0) && ((hash(x * 3, y * 5) & 3) == 0);
        int base;
        if (activeFollicle && gx == 1 && gy == 1) {
            base = 0xFFFEE5DD; // raised follicle highlight
        } else if (activeFollicle && gx == 2 && gy == 2) {
            base = 0xFFD07A68; // deeper follicle pore shadow
        } else if (muscleCrease) {
            base = 0xFFE38E7C; // subtle raw muscle striation crease
        } else {
            int h = hash(x * 5, y * 7) & 31;
            if (h < 8) {
                base = 0xFFE89A88;
            } else if (h < 24) {
                base = 0xFFF4B9A9;
            } else {
                base = 0xFFFBD2C6;
            }
        }
        return shift(base, contourDelta + ((hash(x, y) & 3) - 1) * 2);
    }

    private static void generateBloodPool64(Path path) throws IOException {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                double dx = (x - 31.5) / 22.0;
                double dy = (y - 31.5) / 22.0;
                double angle = Math.atan2(dy, dx);
                double lobe = 1.0 + 0.16 * Math.sin(angle * 3.0 + 0.8) + 0.11 * Math.cos(angle * 5.0 - 0.5);
                double r = Math.hypot(dx, dy) / lobe;

                // Peripheral arterial splatter droplets
                double dDrop1 = Math.hypot(x - 10.5, y - 15.0);
                double dDrop2 = Math.hypot(x - 53.0, y - 20.5);
                double dDrop3 = Math.hypot(x - 48.0, y - 51.5);
                double dDrop4 = Math.hypot(x - 14.0, y - 49.0);
                boolean inDrop = dDrop1 < 2.6 || dDrop2 < 2.2 || dDrop3 < 2.8 || dDrop4 < 2.0;

                if (r < 1.0 || inDrop) {
                    boolean isRim = r > 0.86 || inDrop;
                    boolean isSpec = (x >= 24 && x <= 29 && y == 25) || (x >= 35 && x <= 38 && y == 29);
                    int alpha;
                    int rgb;
                    if (isSpec) {
                        alpha = 0xEA;
                        rgb = 0xB81E24; // wet crimson highlight sheen
                    } else if (r < 0.42 && !inDrop) {
                        alpha = 0xEE;
                        rgb = 0x3D0407; // deep coagulated center
                    } else if (!isRim) {
                        alpha = 0xD8;
                        int h = hash(x * 7, y * 11) & 7;
                        rgb = (h < 3) ? 0x5B070C : 0x760C12;
                    } else {
                        alpha = inDrop ? 0xBA : 0xA2;
                        rgb = 0x8F131A;
                    }
                    img.setRGB(x, y, (alpha << 24) | rgb);
                } else {
                    img.setRGB(x, y, 0x00000000);
                }
            }
        }
        save(path, img);
    }

    private static void generateBladeBlood32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            float v = y / 31.0F;
            for (int x = 0; x < 32; x++) {
                float u = x / 31.0F;
                float streak = ((hash(x * 3, y * 5) & 7) / 7.0F) * 0.22F;
                float coverage = Math.max(0.0F, (v - 0.18F + streak) / 0.82F);
                float edgeBand = (v > 0.68F) ? 0.95F : coverage * 0.72F;
                float endFade = Math.min(1.0F, Math.min(u * 4.0F, (1.0F - u) * 3.5F));
                float alphaF = Math.min(1.0F, edgeBand * endFade);
                int alpha = Math.round(alphaF * 225.0F);
                int r = (v > 0.74F) ? 168 : 122;
                int g = (v > 0.74F) ? 18 : 10;
                int b = (v > 0.74F) ? 22 : 14;
                img.setRGB(x, y, (alpha << 24) | (r << 16) | (g << 8) | b);
            }
        }
        save(path, img);
    }

    private static void generateFeatherSpeck16(Path path) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                double dx = (x - 7.5) / 5.5;
                double dy = (y - 7.5) / 3.2;
                double rot = dx * 0.8 - dy * 0.6;
                double perp = dx * 0.6 + dy * 0.8;
                if (Math.hypot(rot, perp * 1.4) < 0.92) {
                    int c = (Math.abs(perp) < 0.22) ? 0xFFDCD3C5 : 0xFFFAF7F0;
                    img.setRGB(x, y, c);
                } else {
                    img.setRGB(x, y, 0x00000000);
                }
            }
        }
        save(path, img);
    }

    private static void generateFloatingFeather32(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double rx = (x - 15.5) * 0.707 + (y - 15.5) * 0.707;
                double ry = -(x - 15.5) * 0.707 + (y - 15.5) * 0.707;
                double plume = Math.hypot(rx / 11.5, ry / 5.0);
                boolean inQuill = Math.abs(ry) < 0.95 && rx >= -12.5 && rx <= 10.5;
                if (inQuill) {
                    img.setRGB(x, y, (rx < -6.0) ? 0xFFB8AEA0 : 0xFFEAE3D8);
                } else if (plume < 1.0 && rx > -8.5) {
                    int barb = (((int) Math.floor(rx + ry * 1.4)) & 1) == 0 ? 0 : -10;
                    int a = (plume > 0.82) ? 0xA8 : 0xFF;
                    int rgb = shift(0xFFFAF7F1, barb) & 0x00FFFFFF;
                    img.setRGB(x, y, (a << 24) | rgb);
                } else {
                    img.setRGB(x, y, 0x00000000);
                }
            }
        }
        save(path, img);
    }

    // -------------------------------------------------------------------------
    // Pig, Cow, and Sheep 128x128 GeckoLib Atlases & 32x32 Items
    // -------------------------------------------------------------------------
    private static void fillThoracicAndBoneRegions(BufferedImage img) {
        // [32..64, 96..128] Deep crimson thoracic cavity flesh with rib-bed grooves & fascia sheen
        for (int y = 96; y < 128; y++) {
            for (int x = 32; x < 64; x++) {
                int lx = x - 32;
                int ly = y - 96;
                int band = (ly % 6 == 0) ? -14 : 0;
                int fiber = (hash(lx * 3, ly * 5) & 7);
                boolean sheen = (lx == 9 || lx == 22) && (ly % 8 == 3);
                int c;
                if (lx <= 1 || ly <= 1 || lx >= 30 || ly >= 30) {
                    c = 0xFF47080C;
                } else if (sheen) {
                    c = 0xFFC75E62;
                } else if (fiber < 3) {
                    c = shift(0xFF5D0C11, band);
                } else if (fiber < 6) {
                    c = shift(0xFF7D141B, band);
                } else {
                    c = shift(0xFF992128, band);
                }
                img.setRGB(x, y, c);
            }
        }

        // [64..96, 96..128] Ivory rib & spinal bone periosteum with cartilage shading & crimson marrow stain
        for (int y = 96; y < 128; y++) {
            for (int x = 64; x < 96; x++) {
                int lx = x - 64;
                int ly = y - 96;
                boolean edge = lx <= 1 || ly <= 1 || lx >= 30 || ly >= 30;
                boolean joint = ly >= 26 || ly <= 4;
                int grain = ((hash(lx * 5, ly * 3) & 3) - 1) * 4;
                int c;
                if (edge) {
                    c = 0xFFB8A392;
                } else if (joint) {
                    c = (hash(lx, ly) & 3) == 0 ? 0xFFA5343A : 0xFFCDB9AA;
                } else if (lx >= 12 && lx <= 18 && (ly & 3) == 0) {
                    c = 0xFFFBF7EE; // glossy ivory bone ridge
                } else {
                    c = shift(0xFFEBE2D2, grain);
                }
                img.setRGB(x, y, c);
            }
        }
    }

    private static void fillStumpCrossSection(BufferedImage img) {
        for (int y = 32; y < 64; y++) {
            for (int x = 64; x < 96; x++) {
                int lx = x - 64;
                int ly = y - 32;
                double d = Math.hypot(lx - 15.5, ly - 15.5);
                double ang = Math.atan2(ly - 15.5, lx - 15.5);
                int c;
                if (d < 2.5) {
                    c = (d < 1.3) ? 0xFF471014 : 0xFF691A20; // deep dark marrow cavity
                } else if (d < 5.1) {
                    int bone = shift(0xFFF6F0E4, ((hash(lx, ly) & 3) - 1) * 4);
                    c = (d > 4.4) ? 0xFFDDD2C0 : bone; // crisp ivory periosteum ring
                } else if (lx <= 1 || ly <= 1 || lx >= 30 || ly >= 30) {
                    c = 0xFF8C141A; // dark crimson outer ooze rim
                } else if (lx <= 2 || ly <= 2 || lx >= 29 || ly >= 29) {
                    c = 0xFFD88776; // outer skin edge
                } else if (d < 7.2) {
                    c = 0xFF8D1D22; // deep arterial core
                } else {
                    boolean fascicle = Math.abs(Math.sin(ang * 6.0 + d * 0.4)) < 0.25;
                    boolean spec = (lx == 11 || lx == 12) && (ly == 10 || ly == 11);
                    int fiber = (hash(lx * 3, ly) & 7);
                    if (spec) {
                        c = 0xFFF7D5CE; // wet glistening specular highlight
                    } else if (fascicle) {
                        c = 0xFFF2C8BE; // pale connective fascicle
                    } else {
                        c = (fiber < 3) ? 0xFF9E242B : (fiber < 6 ? 0xFFC2373D : 0xFFD65155);
                    }
                }
                img.setRGB(x, y, c);
            }
        }
    }

    private static int samplePigSkin(int bx, int by) {
        int h = hash(bx * 7, by * 11) & 15;
        if (h < 2) return 0xFFE67973;
        if (h < 5) return 0xFFE68583;
        if (h < 10) return 0xFFE6918B;
        if (h < 14) return 0xFFF19E98;
        return 0xFFEEA5A4;
    }

    private static void generatePigCarcassGeoAtlas(Path path) throws IOException {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);

        // [0..64, 0..32] Dorsal pig back shading
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                int c = samplePigSkin(x / 4, y / 4);
                if (y < 4 || y >= 28 || x < 4 || x >= 60) {
                    c = shift(c, -10);
                } else if (Math.abs(x - 31.5) < 4.0) {
                    c = shift(c, 8);
                }
                img.setRGB(x, y, c);
            }
        }

        // [64..128, 0..32] Underbelly pale pig skin
        for (int y = 0; y < 32; y++) {
            for (int x = 64; x < 128; x++) {
                int lx = x - 64;
                int c = ((hash((lx / 4) * 5, (y / 4) * 9) & 3) == 0) ? 0xFFF19E98 : 0xFFEEA5A4;
                img.setRGB(x, y, shift(c, 6));
            }
        }

        // [0..32, 32..64] Flank skin
        for (int y = 32; y < 64; y++) {
            for (int x = 0; x < 32; x++) {
                img.setRGB(x, y, samplePigSkin(x / 4, (y - 32) / 4));
            }
        }

        fillStumpCrossSection(img);

        // [96..128, 32..64] Vanilla 8x8 Pig face with white/black corner eyes
        for (int y = 32; y < 64; y++) {
            for (int x = 96; x < 128; x++) {
                int col = ((x - 96) * 8) / 32;
                int row = ((y - 32) * 8) / 32;
                int c = samplePigSkin(col, row + 8);
                if (row == 3) {
                    if (col == 0 || col == 7) c = 0xFF020001;
                    else if (col == 1 || col == 6) c = 0xFFFFFFFF;
                } else if (row >= 5) {
                    c = (col >= 2 && col <= 5) ? 0xFFE67973 : 0xFFC6615A;
                }
                img.setRGB(x, y, c);
            }
        }

        // [96..128, 80..112] Pig head sides/top/back
        for (int y = 80; y < 112; y++) {
            for (int x = 96; x < 128; x++) {
                img.setRGB(x, y, samplePigSkin((x - 96) / 4, (y - 80) / 4));
            }
        }

        // [96..112, 64..80] Snout 4x3 with dark nostrils & pink highlight
        for (int y = 64; y < 80; y++) {
            for (int x = 96; x < 112; x++) {
                int lx = x - 96;
                int ly = y - 64;
                int col = (lx * 4) / 16;
                int row = (ly * 3) / 16;
                int c = 0xFFF19E98;
                if (row == 1 && (col == 0 || col == 3)) c = 0xFF894746;
                else if (row == 0 && (col == 1 || col == 2)) c = 0xFFFBBEBE;
                else if (row == 2) c = 0xFFE67973;
                img.setRGB(x, y, c);
            }
        }

        // [0..32, 64..96] Pig legs + lower rim
        for (int y = 64; y < 96; y++) {
            for (int x = 0; x < 32; x++) {
                int ly = y - 64;
                int c = samplePigSkin(x / 4, ly / 4);
                if (ly >= 26) c = ((x / 4) % 2 == 0) ? 0xFFC6615A : 0xFFBE504D;
                img.setRGB(x, y, c);
            }
        }

        // [112..128, 64..80] Pig hoof pad
        for (int y = 64; y < 80; y++) {
            for (int x = 112; x < 128; x++) {
                int c = ((hash(x / 2, y / 2) & 3) == 0) ? 0xFF894746 : 0xFFC6615A;
                img.setRGB(x, y, c);
            }
        }

        fillThoracicAndBoneRegions(img);
        save(path, img);
    }

    private static int sampleCowSpotPattern(int lx, int ly) {
        double s1 = Math.hypot((lx - 14.0) / 9.5, (ly - 10.0) / 6.5);
        double s2 = Math.hypot((lx - 44.0) / 11.0, (ly - 21.0) / 7.5);
        double s3 = Math.hypot((lx - 29.0) / 6.5, (ly - 25.0) / 5.5);
        boolean isWhiteSpot = s1 < 1.0 || s2 < 1.0 || s3 < 1.0;
        int bx = lx / 4;
        int by = ly / 4;
        int h = hash(bx * 9, by * 13) & 7;
        if (isWhiteSpot) {
            return (h < 2) ? 0xFFA1A1A1 : 0xFFB3B3B3;
        }
        return (h < 2) ? 0xFF352A1F : (h < 5 ? 0xFF3F3024 : 0xFF443626);
    }

    private static int sampleMarbledBeef(int x, int y, int contour) {
        int h = hash((x / 2) * 5, (y / 2) * 7) & 15;
        boolean fat = ((x + y * 2) % 9 == 0) && h < 6;
        boolean striation = ((x * 2 - y) % 7 == 0) && h > 9;
        int base = fat
                ? 0xFFF4DFD8
                : (striation ? 0xFF7B1B1F : (h < 4 ? 0xFF8C2528 : (h < 11 ? 0xFFA83236 : 0xFFCC464B)));
        return shift(base, contour);
    }

    private static void generateCowCarcassGeoAtlas(Path path, int skinStage) throws IOException {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);

        // [0..64, 0..32] Progressive cow hide -> raw beef dorsal
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                double roll = ((hash((x / 4) * 13, (y / 4) * 19) & 255) / 255.0);
                boolean reveal = skinStage >= 5 || (skinStage > 0 && roll < (skinStage / 5.0) * 0.92);
                if (reveal) {
                    int contour = (int) ((1.0 - Math.abs(x - 31.5) / 32.0) * 10 - 6);
                    img.setRGB(x, y, sampleMarbledBeef(x, y, contour));
                } else {
                    img.setRGB(x, y, sampleCowSpotPattern(x, y));
                }
            }
        }

        // [64..128, 0..32] Contoured raw skinned marbled beef torso with spine ridge
        for (int y = 0; y < 32; y++) {
            for (int x = 64; x < 128; x++) {
                int lx = x - 64;
                double d = Math.abs(lx - 31.5);
                int contour = (int) (Math.cos((d / 32.0) * Math.PI * 0.5) * 8) - 4;
                if (d < 1.8 && y >= 3 && y <= 28) {
                    img.setRGB(x, y, 0xFFEDD6CC); // spine tendon seam
                } else {
                    img.setRGB(x, y, sampleMarbledBeef(lx, y, contour));
                }
            }
        }

        // [0..32, 32..64] Progressive hide flank
        for (int y = 32; y < 64; y++) {
            for (int x = 0; x < 32; x++) {
                int ly = y - 32;
                double roll = ((hash((x / 4) * 17, (ly / 4) * 23) & 255) / 255.0);
                boolean reveal = skinStage >= 5 || (skinStage > 0 && roll < (skinStage / 5.0) * 0.90);
                img.setRGB(x, y, reveal ? sampleMarbledBeef(x, ly, -4) : sampleCowSpotPattern(x, ly));
            }
        }

        // [32..64, 32..64] Raw marbled beef flank/belly
        for (int y = 32; y < 64; y++) {
            for (int x = 32; x < 64; x++) {
                img.setRGB(x, y, sampleMarbledBeef(x - 32, y - 32, 0));
            }
        }

        fillStumpCrossSection(img);

        // [96..128, 32..64] Vanilla Cow 8x8 front face (brown, white patch, eyes, pink muzzle)
        for (int y = 32; y < 64; y++) {
            for (int x = 96; x < 128; x++) {
                int col = ((x - 96) * 8) / 32;
                int row = ((y - 32) * 8) / 32;
                int c = ((col + row) % 3 == 0) ? 0xFF3F3024 : 0xFF443626;
                if (row <= 2 && col >= 2 && col <= 4) c = 0xFFB3B3B3;
                if (row == 3) {
                    if (col == 0 || col == 7) c = 0xFF171414;
                    else if (col == 1 || col == 6) c = 0xFFDCDCDC;
                } else if (row >= 5) {
                    if (row == 5 && (col == 2 || col == 5)) c = 0xFF171414;
                    else if (col >= 1 && col <= 6) c = (row == 7) ? 0xFFCE9191 : 0xFFF7AFAF;
                }
                img.setRGB(x, y, c);
            }
        }

        // [96..128, 80..112] Cow head sides/top
        for (int y = 80; y < 112; y++) {
            for (int x = 96; x < 128; x++) {
                img.setRGB(x, y, sampleCowSpotPattern(x - 96, y - 80));
            }
        }

        // [0..32, 64..96] Cow legs + dark hooves
        for (int y = 64; y < 96; y++) {
            for (int x = 0; x < 32; x++) {
                int ly = y - 64;
                int c;
                if (ly >= 26) {
                    c = (x / 4 % 2 == 0) ? 0xFF171414 : 0xFF2B2421;
                } else if (ly >= 20) {
                    c = ((hash(x / 4, ly / 4) & 1) == 0) ? 0xFFA1A1A1 : 0xFFB3B3B3;
                } else {
                    c = sampleCowSpotPattern(x, ly);
                }
                img.setRGB(x, y, c);
            }
        }

        // [32..64, 64..96] Curled cowhide leather prep flap
        for (int y = 64; y < 96; y++) {
            for (int x = 32; x < 64; x++) {
                int lx = x - 32;
                int ly = y - 64;
                if (lx <= 2 || ly <= 2 || lx >= 29 || ly >= 29) {
                    img.setRGB(x, y, 0xFFB83339); // exposed flesh rim
                } else if (lx <= 5 || ly <= 5) {
                    img.setRGB(x, y, 0xFFCE9191); // hide underside dermis
                } else {
                    img.setRGB(x, y, sampleCowSpotPattern(lx, ly));
                }
            }
        }

        // [96..112, 64..80] Cow udder (#F7AFAF / #CE9191)
        for (int y = 64; y < 80; y++) {
            for (int x = 96; x < 112; x++) {
                int c = ((hash(x / 2, y / 2) & 3) == 0) ? 0xFFCE9191 : 0xFFF7AFAF;
                img.setRGB(x, y, c);
            }
        }

        // [112..128, 64..80] Cow gray horns (#666666 / #A1A1A1)
        for (int y = 64; y < 80; y++) {
            for (int x = 112; x < 128; x++) {
                int ly = y - 64;
                int c = (ly < 6) ? 0xFFB3B3B3 : (ly < 11 ? 0xFF818181 : 0xFF666666);
                img.setRGB(x, y, c);
            }
        }

        fillThoracicAndBoneRegions(img);
        save(path, img);
    }

    private static int sampleWhiteWool(int x, int y, int contour) {
        int bx = x / 4;
        int by = y / 4;
        int h = hash(bx * 11, by * 17) & 15;
        int base = (h < 2) ? 0xFFD4D4D4 : (h < 5 ? 0xFFDFDFDF : (h < 9 ? 0xFFEFEFEF : (h < 13 ? 0xFFF8F8F8 : 0xFFFFFFFF)));
        return shift(base, contour);
    }

    private static int sampleSheepSkin(int bx, int by) {
        int h = hash(bx * 7, by * 13) & 7;
        return (h < 2) ? 0xFFAF886B : (h < 5 ? 0xFFB7947B : 0xFFC09E86);
    }

    private static void generateSheepCarcassGeoAtlas(Path path, int shearStage) throws IOException {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);

        // [0..64, 0..32] Sheared sheep tan skin & leftover sheared wool flecks
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
                int bx = x / 4;
                int by = y / 4;
                double fleckRoll = ((hash(bx * 19, by * 23) & 255) / 255.0);
                boolean fleck = fleckRoll < (0.35 - shearStage * 0.05);
                int c = fleck
                        ? (((hash(bx, by) & 1) == 0) ? 0xFFD2D2D2 : 0xFFDEDEDE)
                        : sampleSheepSkin(bx, by);
                img.setRGB(x, y, c);
            }
        }

        // [64..128, 0..32] Pure white textured dorsal wool (tintable by DyeColor)
        for (int y = 0; y < 32; y++) {
            for (int x = 64; x < 128; x++) {
                int lx = x - 64;
                int contour = (int) ((1.0 - Math.abs(lx - 31.5) / 32.0) * 6 - 4);
                img.setRGB(x, y, sampleWhiteWool(lx, y, contour));
            }
        }

        // [0..32, 32..64] Tan sheep skin for upper leg / underside
        for (int y = 32; y < 64; y++) {
            for (int x = 0; x < 32; x++) {
                img.setRGB(x, y, sampleSheepSkin(x / 4, (y - 32) / 4));
            }
        }

        // [32..64, 32..64] Pure white textured wool coat sides/cuffs (tintable by DyeColor)
        for (int y = 32; y < 64; y++) {
            for (int x = 32; x < 64; x++) {
                img.setRGB(x, y, sampleWhiteWool(x - 32, y - 32, 0));
            }
        }

        fillStumpCrossSection(img);

        // [96..128, 32..64] Vanilla Sheep 6x6 front face (fleece brow, tan skin, white+black eyes, pink nose)
        for (int y = 32; y < 64; y++) {
            for (int x = 96; x < 128; x++) {
                int col = ((x - 96) * 6) / 32;
                int row = ((y - 32) * 6) / 32;
                int c = sampleSheepSkin(col, row + 5);
                if (row == 0) {
                    c = 0xFFECECEC;
                } else if (row == 2) {
                    if (col == 0 || col == 5) c = 0xFF000000;
                    else if (col == 1 || col == 4) c = 0xFFFFFFFF;
                } else if (row >= 4 && (col == 2 || col == 3)) {
                    c = (row == 4) ? 0xFFFFB8B8 : 0xFFE69494;
                }
                img.setRGB(x, y, c);
            }
        }

        // [96..128, 80..112] Sheep head sides/back
        for (int y = 80; y < 112; y++) {
            for (int x = 96; x < 128; x++) {
                int ly = y - 80;
                int c = (ly < 8) ? 0xFFDEDEDE : sampleSheepSkin((x - 96) / 4, ly / 4);
                img.setRGB(x, y, c);
            }
        }

        // [0..32, 64..96] Tan sheep legs + dark hooves (#57463A)
        for (int y = 64; y < 96; y++) {
            for (int x = 0; x < 32; x++) {
                int ly = y - 64;
                int c = (ly >= 26) ? 0xFF57463A : ((ly < 6) ? 0xFFD2D2D2 : sampleSheepSkin(x / 4, ly / 4));
                img.setRGB(x, y, c);
            }
        }

        // [32..64, 64..96] Fluffy wool prep zone clumps (pure white so DyeColor tints cleanly)
        for (int y = 64; y < 96; y++) {
            for (int x = 32; x < 64; x++) {
                img.setRGB(x, y, sampleWhiteWool(x - 32, y - 64, 4));
            }
        }

        fillThoracicAndBoneRegions(img);
        save(path, img);
    }

    // -------------------------------------------------------------------------
    // 32x32 Item Textures for Pig, Cow, Sheep
    // -------------------------------------------------------------------------
    private static void generateDeadPigCarcassItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (inEllipse(x, y, 17.5, 16.0, 9.5, 6.2)) {
                    int shade = (int) ((16.0 - y) * 2.2) + ((hash(x, y) & 3) - 1) * 4;
                    img.setRGB(x, y, shift(0xFFE6918B, shade));
                }
                if (inEllipse(x, y, 8.5, 17.0, 4.4, 4.2)) {
                    img.setRGB(x, y, shift(0xFFF19E98, (int) ((17.0 - y) * 2.0)));
                }
                if (inEllipse(x, y, 4.8, 18.2, 1.8, 1.6)) {
                    img.setRGB(x, y, 0xFF894746); // snout
                }
                if (x >= 7 && x <= 9 && y == 16) img.setRGB(x, y, 0xFF020001);
                if (inEllipse(x, y, 13.0, 22.5, 2.0, 2.4) || inEllipse(x, y, 22.0, 22.5, 2.0, 2.4)) {
                    img.setRGB(x, y, y > 23 ? 0xFFC6615A : 0xFFE67973);
                }
            }
        }
        save(path, outline(img, 0xFF4F2422));
    }

    private static void generatePigHeadItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (x >= 8 && x <= 23 && y >= 7 && y <= 22) {
                    int shade = (int) ((14.0 - y) * 1.6) + ((hash(x, y) & 3) - 1) * 3;
                    img.setRGB(x, y, shift(0xFFF19E98, shade));
                }
                if (y >= 13 && y <= 14) {
                    if (x == 9 || x == 22) img.setRGB(x, y, 0xFF020001);
                    else if (x == 10 || x == 21) img.setRGB(x, y, 0xFFFFFFFF);
                }
                if (x >= 12 && x <= 19 && y >= 15 && y <= 20) {
                    img.setRGB(x, y, 0xFFEEA5A4);
                    if ((y == 17 || y == 18) && (x == 13 || x == 18)) img.setRGB(x, y, 0xFF894746);
                }
                if (y >= 22 && y <= 24 && x >= 11 && x <= 20) {
                    img.setRGB(x, y, 0xFFB83339);
                }
            }
        }
        save(path, outline(img, 0xFF4F2422));
    }

    private static void generatePorkCutItem(Path path, boolean cooked, int variant) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int base = cooked ? 0xFFC77D44 : 0xFFEA8D88;
        int hi = cooked ? 0xFFE6A56B : 0xFFF9C5C0;
        int dark = cooked ? 0xFF834218 : 0xFFB95452;
        int outlineCol = cooked ? 0xFF47240E : 0xFF5A2524;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                boolean inside = switch (variant) {
                    case 0 -> inEllipse(x, y, 16.0, 15.5, 9.2, 6.8);
                    case 1 -> inEllipse(x, y, 17.5, 14.5, 8.2, 7.2) || inEllipse(x, y, 9.5, 20.5, 3.8, 3.2);
                    default -> inEllipse(x, y, 16.0, 15.5, 10.5, 5.8);
                };
                if (inside) {
                    int c = (y < 12) ? hi : (y > 19 ? dark : shift(base, ((hash(x, y) & 3) - 1) * 5));
                    if (!cooked && (x + y * 2) % 7 == 0 && y < 17) c = 0xFFFCE6E2; // fat cap
                    if (cooked && (x + y) % 6 == 0) c = 0xFF703410;
                    img.setRGB(x, y, c);
                }
                if (variant == 1 && inEllipse(x, y, 7.2, 22.8, 1.8, 1.8)) {
                    img.setRGB(x, y, 0xFFF2ECE1);
                }
            }
        }
        save(path, outline(img, outlineCol));
    }

    private static void generateDeadCowCarcassItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (inEllipse(x, y, 18.0, 16.0, 10.2, 6.8)) {
                    boolean spot = inEllipse(x, y, 15.0, 13.5, 3.8, 2.5) || inEllipse(x, y, 22.0, 17.5, 3.2, 2.2);
                    img.setRGB(x, y, spot ? 0xFFB3B3B3 : 0xFF443626);
                }
                if (inEllipse(x, y, 8.0, 17.0, 4.2, 4.2)) {
                    img.setRGB(x, y, y > 18 ? 0xFFF7AFAF : 0xFF3F3024);
                }
                if ((x == 5 && y >= 11 && y <= 13) || (x == 10 && y >= 11 && y <= 13)) {
                    img.setRGB(x, y, 0xFFA1A1A1); // horns
                }
                if (inEllipse(x, y, 12.5, 23.0, 1.8, 3.0) || inEllipse(x, y, 23.0, 23.0, 1.8, 3.0)) {
                    img.setRGB(x, y, y > 24 ? 0xFF171414 : 0xFF352A1F);
                }
            }
        }
        save(path, outline(img, 0xFF1C1612));
    }

    private static void generateCowHeadItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (x >= 8 && x <= 23 && y >= 8 && y <= 23) {
                    boolean whitePatch = x >= 12 && x <= 18 && y >= 8 && y <= 13;
                    int c = whitePatch ? 0xFFB3B3B3 : ((y >= 18) ? 0xFFF7AFAF : 0xFF443626);
                    img.setRGB(x, y, c);
                }
                if ((x >= 5 && x <= 7 && y >= 7 && y <= 11) || (x >= 24 && x <= 26 && y >= 7 && y <= 11)) {
                    img.setRGB(x, y, 0xFFA1A1A1); // horns
                }
                if (y >= 14 && y <= 15) {
                    if (x == 9 || x == 22) img.setRGB(x, y, 0xFF171414);
                    else if (x == 10 || x == 21) img.setRGB(x, y, 0xFFDCDCDC);
                }
                if (y >= 19 && y <= 20 && (x == 11 || x == 20)) img.setRGB(x, y, 0xFF171414);
                if (y >= 23 && y <= 25 && x >= 11 && x <= 20) img.setRGB(x, y, 0xFFA83236);
            }
        }
        save(path, outline(img, 0xFF1C1612));
    }

    private static void generateBeefCutItem(Path path, boolean cooked, int variant) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int base = cooked ? 0xFF8D4722 : 0xFFA83236;
        int hi = cooked ? 0xFFB8693B : 0xFFD25154;
        int dark = cooked ? 0xFF562811 : 0xFF751D20;
        int outlineCol = cooked ? 0xFF33160A : 0xFF451214;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                boolean inside = switch (variant) {
                    case 0 -> inEllipse(x, y, 16.0, 15.5, 9.5, 6.8);
                    case 1 -> inEllipse(x, y, 17.5, 14.5, 8.0, 6.5) || pointToSegDist(x, y, 6.5, 24.5, 14.5, 17.5) < 2.1;
                    default -> inEllipse(x, y, 16.0, 15.5, 10.6, 7.2);
                };
                if (inside) {
                    int c = (y < 12) ? hi : (y > 19 ? dark : shift(base, ((hash(x, y) & 3) - 1) * 5));
                    if (!cooked && ((x - y) % 5 == 0) && x > 9 && x < 23) c = 0xFFF2DDD6; // marbling
                    if (cooked && (x + y) % 5 == 0) c = 0xFF421C0A;
                    img.setRGB(x, y, c);
                }
                if (variant == 1 && inEllipse(x, y, 6.2, 24.5, 2.2, 2.2)) {
                    img.setRGB(x, y, 0xFFF2ECE1);
                }
            }
        }
        save(path, outline(img, outlineCol));
    }

    private static void generateDeadSheepCarcassItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (inEllipse(x, y, 18.0, 15.5, 9.8, 7.0)) {
                    img.setRGB(x, y, sampleWhiteWool(x, y, (int) ((15.5 - y) * 1.5)));
                }
                if (inEllipse(x, y, 8.2, 16.5, 3.8, 3.8)) {
                    img.setRGB(x, y, y < 14 ? 0xFFEFEFEF : 0xFFC09E86);
                }
                if (x >= 7 && x <= 8 && y == 16) img.setRGB(x, y, 0xFF000000);
                if (inEllipse(x, y, 13.0, 22.8, 1.6, 2.6) || inEllipse(x, y, 22.5, 22.8, 1.6, 2.6)) {
                    img.setRGB(x, y, y > 24 ? 0xFF57463A : 0xFFB7947B);
                }
            }
        }
        save(path, outline(img, 0xFF362C24));
    }

    private static void generateSheepHeadItem(Path path) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (x >= 9 && x <= 22 && y >= 7 && y <= 22) {
                    int c = (y <= 10 || x == 9 || x == 22) ? 0xFFECECEC : 0xFFC09E86;
                    img.setRGB(x, y, c);
                }
                if (y >= 13 && y <= 14) {
                    if (x == 10 || x == 21) img.setRGB(x, y, 0xFF000000);
                    else if (x == 11 || x == 20) img.setRGB(x, y, 0xFFFFFFFF);
                }
                if (y >= 18 && y <= 20 && x >= 14 && x <= 17) img.setRGB(x, y, 0xFFFFB8B8);
                if (y >= 22 && y <= 24 && x >= 12 && x <= 19) img.setRGB(x, y, 0xFFA83236);
            }
        }
        save(path, outline(img, 0xFF362C24));
    }

    private static void generateLambCutItem(Path path, boolean cooked, int variant) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int base = cooked ? 0xFF9E5A31 : 0xFFCB4A4E;
        int hi = cooked ? 0xFFC87D4B : 0xFFE97B7E;
        int dark = cooked ? 0xFF633215 : 0xFF8C282B;
        int outlineCol = cooked ? 0xFF3B1B0C : 0xFF4D1819;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                boolean inside = switch (variant) {
                    case 0 -> inEllipse(x, y, 16.0, 15.5, 8.8, 6.2);
                    case 1 -> inEllipse(x, y, 18.0, 13.8, 7.2, 6.0) || pointToSegDist(x, y, 6.0, 25.0, 14.0, 17.5) < 1.9;
                    default -> inEllipse(x, y, 16.5, 16.5, 9.2, 5.2);
                };
                if (inside) {
                    int c = (y < 13) ? hi : (y > 19 ? dark : shift(base, ((hash(x, y) & 3) - 1) * 5));
                    if (cooked && (x + y) % 5 == 0) c = 0xFF4E240E;
                    img.setRGB(x, y, c);
                }
                if (variant == 1 && inEllipse(x, y, 5.8, 25.0, 2.0, 2.0)) {
                    img.setRGB(x, y, 0xFFF2ECE1);
                }
                if (variant == 2 && (y >= 8 && y <= 13) && (x == 10 || x == 14 || x == 18 || x == 22)) {
                    img.setRGB(x, y, 0xFFF2ECE1); // rack of lamb rib bone tips
                }
            }
        }
        save(path, outline(img, outlineCol));
    }

    private static void generateRibsCutItem(Path path, boolean cooked, boolean beef) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int base = cooked ? (beef ? 0xFF8B4520 : 0xFFC57B42) : (beef ? 0xFFA63135 : 0xFFE98A85);
        int hi = cooked ? (beef ? 0xFFB56639 : 0xFFE6A46A) : (beef ? 0xFFD04E52 : 0xFFF7C0BB);
        int dark = cooked ? (beef ? 0xFF53250F : 0xFF7F3F16) : (beef ? 0xFF721B1E : 0xFFB4504E);
        int outlineCol = cooked ? 0xFF33160A : 0xFF471214;

        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                // Curved rib-rack meat slab
                if (inEllipse(x, y, 16.0, 17.0, 10.5, 6.2)) {
                    int c = (y < 14) ? hi : (y > 20 ? dark : shift(base, ((hash(x, y) & 3) - 1) * 5));
                    if (!cooked && ((x + y) % 6 == 0) && y < 19) {
                        c = 0xFFF4E1DC; // fat marbling
                    }
                    if (cooked && (x + y) % 5 == 0) {
                        c = 0xFF461D0B; // sear stripe
                    }
                    img.setRGB(x, y, c);
                }
                // 4 arched ivory rib bones protruding cleanly across top & bottom
                for (int r = 0; r < 4; r++) {
                    double rx = 9.0 + r * 4.5;
                    if (pointToSegDist(x, y, rx - 0.8, 9.0, rx + 0.8, 22.5) < 1.35) {
                        boolean tip = y <= 11 || y >= 21;
                        if (tip || ((x + y) & 1) == 0 || y < 13) {
                            img.setRGB(x, y, y <= 10 ? 0xFFF7F2E6 : 0xFFE6DAC6);
                        }
                    }
                }
            }
        }
        save(path, outline(img, outlineCol));
    }

    private static void generateOrganTissue64(Path path) throws IOException {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                double n = ((hash(x / 2, y / 2) & 255) / 255.0) * 0.55
                        + ((hash(x, y) & 255) / 255.0) * 0.45;
                double vein = Math.abs(Math.sin(x * 0.28 + Math.cos(y * 0.22) * 2.2)
                        + Math.cos(y * 0.31 - Math.sin(x * 0.19) * 1.8));
                int base = 212 + (int) ((n - 0.5) * 34.0);
                if (vein < 0.26) {
                    base -= 44; // subtle dark vascular marbling
                } else if (vein > 1.72 && (hash(x * 3, y * 5) & 7) == 0) {
                    base = Math.min(255, base + 26); // wet specular highlight
                }
                int r = clamp(base);
                int g = clamp((int) (base * 0.90));
                int b = clamp((int) (base * 0.92));
                img.setRGB(x, y, (0xFF << 24) | (r << 16) | (g << 8) | b);
            }
        }
        save(path, img);
    }

    private static void generateBloodDroplet32(Path path, int variant) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        double cx = 16.0 + (variant - 1.5) * 0.8;
        double cy = 16.0;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double dx = x - cx;
                double dy = y - cy;
                double ang = Math.atan2(dy, dx);
                double radMod = 1.0 + 0.16 * Math.sin(ang * 3.0 + variant * 1.4)
                        + 0.10 * Math.cos(ang * 5.0 - variant);
                double dist = Math.hypot(dx, dy);
                double maxR = 10.5 * radMod;
                if (dist <= maxR) {
                    double norm = dist / maxR;
                    int val = norm > 0.82 ? 156 : (norm < 0.32 && dx < 1.0 && dy < 1.0 ? 255 : 226);
                    int alpha = norm > 0.90 ? (int) (255 * (1.0 - (norm - 0.90) / 0.10)) : 255;
                    alpha = clamp(Math.max(alpha, 120));
                    int sheen = (dist < 4.2 && dx < -0.5 && dy < -0.5) ? 255 : val;
                    int gVal = (dist < 4.2 && dx < -0.5 && dy < -0.5) ? 242 : (int) (val * 0.94);
                    img.setRGB(x, y, (alpha << 24) | (sheen << 16) | (gVal << 8) | gVal);
                }
            }
        }
        save(path, img);
    }

    private static void generateBloodMist32(Path path, int variant) throws IOException {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double dx = x - 15.5;
                double dy = y - 15.5;
                double dist = Math.hypot(dx, dy);
                double jitter = ((hash(x + variant * 17, y - variant * 13) & 255) / 255.0) * 0.35;
                double falloff = 1.0 - (dist / 15.2);
                if (falloff > 0.0) {
                    double a = Math.pow(Math.max(0.0, falloff - jitter * 0.45), 1.35);
                    int alpha = clamp((int) (a * 215.0));
                    if (alpha > 8) {
                        int lum = clamp(205 + (int) (falloff * 42.0));
                        img.setRGB(x, y, (alpha << 24) | (lum << 16) | ((int) (lum * 0.92) << 8) | (int) (lum * 0.92));
                    }
                }
            }
        }
        save(path, img);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private static BufferedImage outline(BufferedImage src, int outlineArgb) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = src.getRGB(x, y);
                if ((c >>> 24) != 0) {
                    dst.setRGB(x, y, c);
                    continue;
                }
                boolean neighborOpaque =
                        isOpaque(src, x - 1, y) || isOpaque(src, x + 1, y)
                                || isOpaque(src, x, y - 1) || isOpaque(src, x, y + 1);
                if (neighborOpaque) {
                    dst.setRGB(x, y, outlineArgb);
                }
            }
        }
        return dst;
    }

    private static boolean isOpaque(BufferedImage img, int x, int y) {
        if (x < 0 || y < 0 || x >= img.getWidth() || y >= img.getHeight()) {
            return false;
        }
        return (img.getRGB(x, y) >>> 24) != 0;
    }

    private static boolean inEllipse(double x, double y, double cx, double cy, double rx, double ry) {
        double dx = (x - cx) / rx;
        double dy = (y - cy) / ry;
        return dx * dx + dy * dy <= 1.0;
    }

    private static double pointToSegDist(double px, double py, double x1, double y1, double x2, double y2) {
        double vx = x2 - x1;
        double vy = y2 - y1;
        double wx = px - x1;
        double wy = py - y1;
        double len2 = vx * vx + vy * vy;
        double t = (len2 <= 1e-6) ? 0.0 : Math.max(0.0, Math.min(1.0, (wx * vx + wy * vy) / len2));
        return Math.hypot(px - (x1 + t * vx), py - (y1 + t * vy));
    }

    private static int hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    private static int shift(int argb, int delta) {
        int a = (argb >>> 24) & 0xFF;
        int r = clamp(((argb >>> 16) & 0xFF) + delta);
        int g = clamp(((argb >>> 8) & 0xFF) + delta);
        int b = clamp((argb & 0xFF) + delta);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static void save(Path path, BufferedImage img) throws IOException {
        Files.createDirectories(path.getParent());
        ImageIO.write(img, "PNG", path.toFile());
    }
}
