package com.example.EcolePrimaire.DTO;

import java.util.List;
import java.util.Map;

public class EmploiTempsDTO {

    private List<String> jours;
    private List<String> heures;
    private Map<String, Map<String, String>> planning;

    public List<String> getJours() { return jours; }
    public void setJours(List<String> jours) { this.jours = jours; }

    public List<String> getHeures() { return heures; }
    public void setHeures(List<String> heures) { this.heures = heures; }

    public Map<String, Map<String, String>> getPlanning() { return planning; }
    public void setPlanning(Map<String, Map<String, String>> planning) { this.planning = planning; }
}