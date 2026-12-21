package com.example.myfitcoach.exercise;

public class BasicExercise {
    protected String exName;
    protected String targetMuscle;
    protected String video;
    protected int sets;
    protected int reps;
    protected int strengthOrCardio;

    public BasicExercise() {
    }

    public BasicExercise(String exName, String targetMuscle, String video, int sets, int reps, int strengthOrCardio) {
        this.exName = exName;
        this.targetMuscle = targetMuscle;
        this.video = video;
        this.sets = sets;
        this.reps = reps;
        this.strengthOrCardio = strengthOrCardio;
    }

    public String getExName() {
        return exName;
    }

    public void setExName(String exName) {
        this.exName = exName;
    }

    public String getTargetMuscle() {
        return targetMuscle;
    }

    public void setTargetMuscle(String targetMuscle) {
        this.targetMuscle = targetMuscle;
    }

    public String getVideo() {
        return video;
    }

    public void setVideo(String video) {
        this.video = video;
    }

    public int getSets() {
        return sets;
    }

    public void setSets(int sets) {
        this.sets = sets;
    }

    public int getReps() {
        return reps;
    }

    public void setReps(int reps) {
        this.reps = reps;
    }

    public int getStrengthOrCardio() {
        return strengthOrCardio;
    }

    public void setStrengthOrCardio(int strengthOrCardio) {
        this.strengthOrCardio = strengthOrCardio;
    }

    @androidx.annotation.NonNull
    @Override
    public String toString() {
        return "BasicExercise{" +
                "exName='" + exName + '\'' +
                ", targetMuscle='" + targetMuscle + '\'' +
                ", video='" + video + '\'' +
                ", sets=" + sets +
                ", reps=" + reps +
                ", strengthOrCardio=" + strengthOrCardio +
                '}';
    }
}
