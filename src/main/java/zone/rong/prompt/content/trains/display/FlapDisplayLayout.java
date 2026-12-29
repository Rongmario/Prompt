/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.display;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** How one line of a display board is split into sections. */
public class FlapDisplayLayout {

    private static final String DEFAULT = "Default";

    private String key;

    private List<FlapDisplaySection> sections;

    public FlapDisplayLayout(int maxCharCount) {
        this.loadDefault(maxCharCount);
    }

    public void loadDefault(int maxCharCount) {
        this.configure(DEFAULT, List.of(new FlapDisplaySection(
            maxCharCount * FlapDisplaySection.MONOSPACE, "alphabet", false, false)));
    }

    public boolean isDefault() {
        return this.isLayout(DEFAULT);
    }

    public boolean isLayout(String key) {
        return this.key.equals(key);
    }

    public void configure(String key, List<FlapDisplaySection> sections) {
        this.key = key;
        this.sections = sections;
    }

    public List<FlapDisplaySection> getSections() {
        return this.sections;
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Key", this.key);
        NBTTagList list = new NBTTagList();
        for (FlapDisplaySection section : this.sections) {
            list.appendTag(section.write());
        }
        tag.setTag("Sections", list);
        return tag;
    }

    /** Sections of an unchanged layout are kept, so their flaps turn from what they show. */
    void read(NBTTagCompound tag, boolean transition) {
        NBTTagList list = tag.getTagList("Sections", 10);
        if (!tag.getString("Key").equals(this.key) || list.tagCount() != this.sections.size()) {
            List<FlapDisplaySection> created = new ArrayList<>();
            for (int i = 0; i < list.tagCount(); i++) {
                created.add(FlapDisplaySection.create(list.getCompoundTagAt(i)));
            }
            this.configure(tag.getString("Key"), created);
        }
        for (int i = 0; i < list.tagCount(); i++) {
            this.sections.get(i).read(list.getCompoundTagAt(i), transition);
        }
    }
}
