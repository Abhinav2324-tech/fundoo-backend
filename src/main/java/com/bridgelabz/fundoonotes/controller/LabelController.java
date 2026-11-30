/*
 * Exposes the Fundoo label endpoints and delegates changes to the label
 * service.
 */
package com.bridgelabz.fundoonotes.controller;

import com.bridgelabz.fundoonotes.dto.LabelDtos.View;
import com.bridgelabz.fundoonotes.dto.LabelDtos.Write;
import com.bridgelabz.fundoonotes.service.LabelService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/labels")
public class LabelController {
    private final LabelService labels;

    public LabelController(LabelService labels) {
        // Store the values needed by the label controller.
        this.labels = labels;
    }

    @GetMapping
    public List<View> list(@AuthenticationPrincipal Long owner) {
        return labels.list(owner);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public View create(@AuthenticationPrincipal Long owner, @Valid @RequestBody Write request) {
        return labels.create(owner, request.name());
    }

    @PutMapping("/{id}")
    public View rename(@AuthenticationPrincipal Long owner, @PathVariable Long id, @Valid @RequestBody Write request) {
        return labels.rename(owner, id, request.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long owner, @PathVariable Long id) {
        // Remove the selected record from storage.
        labels.delete(owner, id);
    }
}
