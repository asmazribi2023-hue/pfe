package com.example.EcolePrimaire.DTO;

import lombok.Data;
import java.util.List;

@Data
public class ImportResultDTO {
    private int imported;
    private List<String> errors;
}
