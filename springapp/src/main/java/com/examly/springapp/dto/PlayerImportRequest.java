package com.examly.springapp.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PlayerImportRequest(@NotEmpty @Size(max = 1000) List<@NotNull @Valid PlayerRequest> players) {
}
