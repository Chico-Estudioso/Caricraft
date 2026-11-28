package com.chicoestudioso.caricraft.core.quests;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Misión del libro. La clave es global ({@code capitulo/mision}) y de ella sale el id de FTB Quests. */
public final class QuestDef {
    private final String key;
    private final ChapterDef chapter;
    private double x;
    private double y;
    private String shape;
    private double size;
    private String icon;
    private QuestText title;
    private QuestText subtitle;
    private final List<QuestText> description = new ArrayList<>();
    private final List<QuestTask> tasks = new ArrayList<>();
    private final List<QuestReward> rewards = new ArrayList<>();
    private final List<QuestDef> dependencies = new ArrayList<>();
    private boolean optional;
    private boolean anyDependency;

    QuestDef(String key, ChapterDef chapter) {
        this.key = key;
        this.chapter = chapter;
    }

    public QuestDef at(double x, double y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public QuestDef shape(String shape) {
        this.shape = shape;
        return this;
    }

    public QuestDef size(double size) {
        this.size = size;
        return this;
    }

    /** Misión destacada: más grande y con forma propia. */
    public QuestDef milestone() {
        return shape("gear").size(1.5);
    }

    public QuestDef icon(String itemId) {
        this.icon = itemId;
        return this;
    }

    public QuestDef title(String es, String en) {
        this.title = QuestText.of(es, en);
        return this;
    }

    public QuestDef subtitle(String es, String en) {
        this.subtitle = QuestText.of(es, en);
        return this;
    }

    /** Una línea de la descripción ({@code ""} para un salto de párrafo). */
    public QuestDef line(String es, String en) {
        description.add(QuestText.of(es, en));
        return this;
    }

    public QuestDef task(QuestTask task) {
        tasks.add(task);
        return this;
    }

    public QuestDef task(PokeGoal goal) {
        return task(goal.task());
    }

    public QuestDef reward(QuestReward reward) {
        rewards.add(reward);
        return this;
    }

    public QuestDef carins(long amount) {
        return reward(QuestReward.carins(amount));
    }

    public QuestDef item(String itemId, int count) {
        return reward(QuestReward.item(itemId, count));
    }

    public QuestDef xp(int points) {
        return reward(QuestReward.xp(points));
    }

    public QuestDef after(QuestDef... deps) {
        for (QuestDef dep : deps) {
            if (dep != null) {
                dependencies.add(dep);
            }
        }
        return this;
    }

    /** Basta con completar una de las dependencias. */
    public QuestDef anyDependency() {
        this.anyDependency = true;
        return this;
    }

    /** No cuenta para completar el capítulo. */
    public QuestDef optional() {
        this.optional = true;
        return this;
    }

    public String key() {
        return key;
    }

    public String id() {
        return QuestIds.hex(key);
    }

    public ChapterDef chapter() {
        return chapter;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public String shape() {
        return shape;
    }

    public double size() {
        return size;
    }

    public String icon() {
        return icon;
    }

    public QuestText title() {
        return title;
    }

    public QuestText subtitle() {
        return subtitle;
    }

    public List<QuestText> description() {
        return Collections.unmodifiableList(description);
    }

    public List<QuestTask> tasks() {
        return Collections.unmodifiableList(tasks);
    }

    public List<QuestReward> rewards() {
        return Collections.unmodifiableList(rewards);
    }

    public List<QuestDef> dependencies() {
        return Collections.unmodifiableList(dependencies);
    }

    public boolean isOptional() {
        return optional;
    }

    public boolean isAnyDependency() {
        return anyDependency;
    }

    public long totalCarins() {
        return rewards.stream().mapToLong(QuestReward::carins).sum();
    }
}
