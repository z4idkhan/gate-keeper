package in.gatekeeper.management.controller;

import in.gatekeeper.management.dto.requestdto.OrganizationRequest;
import in.gatekeeper.management.dto.requestdto.OrganizationStatusRequest;
import in.gatekeeper.management.dto.responsedto.OrganizationResponse;
import in.gatekeeper.management.service.OrganizationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/platform/organization")
public class PlatformOrganizationControler {
    private final OrganizationService organizationService;

    //  Organization Admin CRUD operation
    @GetMapping
    public ResponseEntity <List<OrganizationResponse>> findAll(){
        return ResponseEntity.ok(organizationService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganizationResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(organizationService.findById(id));
    }

    @PostMapping
    public ResponseEntity<OrganizationResponse> create(@Valid @RequestBody OrganizationRequest req) {
        return ResponseEntity.status(201)
                .body(organizationService.create(req));
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrganizationResponse> update(@PathVariable Long id,
                                                       @Valid @RequestBody OrganizationRequest req) {
        return ResponseEntity.ok(organizationService.update(id, req));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<OrganizationResponse> changeStatus(@PathVariable Long id,
                                                             @Valid @RequestBody OrganizationStatusRequest req) {
        return ResponseEntity.ok(organizationService.changeStatus(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        organizationService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
