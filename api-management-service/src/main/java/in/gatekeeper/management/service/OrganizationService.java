package in.gatekeeper.management.service;

import in.gatekeeper.management.dto.requestdto.OrganizationRequest;
import in.gatekeeper.management.dto.requestdto.OrganizationStatusRequest;
import in.gatekeeper.management.dto.requestdto.TenantAdminRequest;
import in.gatekeeper.management.dto.responsedto.OrganizationResponse;
import in.gatekeeper.management.dto.responsedto.TenantAdminResponse;
import in.gatekeeper.management.entity.ManagementUser;
import in.gatekeeper.management.entity.Organization;
import in.gatekeeper.management.entity.OrganizationStatus;
import in.gatekeeper.management.entity.Role;
import in.gatekeeper.management.repository.ManagementUserRepository;
import in.gatekeeper.management.repository.OrganizationRepository;
import in.gatekeeper.management.repository.RoleRepository;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.common.errors.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Getter
@Service

public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final ManagementUserRepository managementUserRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

//Organization Admin CRUD operation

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

// Tenant Admin CRUD operation


    @Transactional
    public TenantAdminResponse createTenantAdmin(long organizationId,
                                                 @Valid TenantAdminRequest request) {

        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organization not found"));

        if (managementUserRepository.findByOrganizationId(organizationId).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This organization already has a tenant administrator");
        }

        if (managementUserRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Username already exists");
        }

        Role role = roleRepository.findByName("TENANT_ADMIN")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "TENANT_ADMIN role is missing"));

        ManagementUser user = new ManagementUser();
        user.setOrganization(organization);
        user.setRole(role);
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setEnabled(request.isEnabled());
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        managementUserRepository.save(user);

        return TenantAdminResponse.from(user);
    }


    @Transactional(readOnly = true)
    public TenantAdminResponse findTenantAdmin(long organizationId) {
        return TenantAdminResponse.from(getTenantAdminEntity(organizationId));
    }

    @Transactional
    public TenantAdminResponse updateTenantAdmin(Long organizationId, TenantAdminRequest request) {
        ManagementUser user = getTenantAdminEntity(organizationId);

        if(!user.getUsername().equals(request.getUsername())
                && managementUserRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }

        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setEnabled(request.isEnabled());
        user.setUpdatedAt(LocalDateTime.now());

        return TenantAdminResponse.from(user);
    }

    @Transactional
    public void deleteTenantAdmin(Long organizationId) {
        long startedAt = System.nanoTime();

        ManagementUser user = getTenantAdminEntity(organizationId);

        managementUserRepository.delete(user);
    }


// Basically ye ek method hai jo Database se TenantAdmin find karke samne la deta jo karna hai isse karo
    private ManagementUser getTenantAdminEntity(Long organizationId) {
        getOrganization(organizationId);
        return managementUserRepository.findByOrganizationId(organizationId)
                .orElseThrow(() -> new ResponseStatusException
                        (HttpStatus.NOT_FOUND, "Tenant administrator not found"));
    }

// Basically ye ek method hai jo Database se Organization find karke samne la deta jo karna hai isse karo
    private Organization getOrganization(Long id) {
        return organizationRepository.findByIdAndStatusNot(id, OrganizationStatus.DELETED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
    }

    private void checkUnique(String name, String slug, Long currentId) {
        if(organizationRepository.existsByNameIgnoreCase(name)) {
            Organization current = currentId == null ?
                    null : organizationRepository.findById(currentId).orElse(null);

            if(current == null || !current.getName().equalsIgnoreCase(name)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Organization name already exists");
            }
        }

        if(organizationRepository.existsBySlugIgnoreCase(slug)) {
            Organization current = currentId == null ?
                    null : organizationRepository.findById(currentId).orElse(null);

            if(current == null || !current.getSlug().equalsIgnoreCase(slug)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Organization slug already exists");
            }
        }
    }
}
