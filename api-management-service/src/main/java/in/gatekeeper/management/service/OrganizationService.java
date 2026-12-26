package in.gatekeeper.management.service;

import in.gatekeeper.management.dto.requestdto.OrganizationRequest;
import in.gatekeeper.management.dto.requestdto.OrganizationStatusRequest;
import in.gatekeeper.management.dto.responsedto.OrganizationResponse;
import in.gatekeeper.management.entity.Organization;
import in.gatekeeper.management.entity.OrganizationStatus;
import in.gatekeeper.management.repository.OrganizationRepository;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Getter
@Service

public class OrganizationService {

    private final OrganizationRepository organizationRepository;

    //  Organization Admin CRUD operation

    public List<OrganizationResponse> findAll() {
        List<OrganizationResponse> resp = new ArrayList<>();

        for (Organization organization : organizationRepository.findAllByStatusNot(OrganizationStatus.DELETED))
        {
            resp.add(OrganizationResponse.from(organization));
        }
        return resp;
    }

    public OrganizationResponse findById(Long id) {
        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Organization not found"));
        return OrganizationResponse.from(organization);
    }

    public OrganizationResponse create(@Valid OrganizationRequest req) {
        Organization org = new Organization();
        org.setName(req.getName());
        org.setSlug(req.getSlug());
        org.setStatus(OrganizationStatus.ACTIVE);
        org.setUpdatedAt(LocalDateTime.now());
        org.setCreatedAt(LocalDateTime.now());

        organizationRepository.save(org);

        return OrganizationResponse.from(org);

    }


    public OrganizationResponse update(Long id, @Valid OrganizationRequest req) {
        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Organization not found"));

        organization.setName(req.getName());
        organization.setSlug(req.getSlug());
        organization.setUpdatedAt(LocalDateTime.now());

        organizationRepository.save(organization);

        return OrganizationResponse.from(organization);
    }

    public OrganizationResponse changeStatus(Long id, @Valid OrganizationStatusRequest req) {
        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Organization not found"));

        organization.setStatus(req.getStatus());
        organization.setUpdatedAt(LocalDateTime.now());

        organizationRepository.save(organization);

        return OrganizationResponse.from(organization);
    }

    public void delete(Long id) {
        if (organizationRepository.existsById(id)){
            organizationRepository.deleteById(id);
        }
        else {
            throw new RuntimeException("Organization not found");
        }
    }

}
