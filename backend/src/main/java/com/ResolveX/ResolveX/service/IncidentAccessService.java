package com.ResolveX.ResolveX.service;

import com.ResolveX.ResolveX.entity.Incident;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

@Service
public class IncidentAccessService {

    public boolean canAccessIncident(Incident incident, Authentication authentication) {
        if (hasRole(authentication, "ADMIN")) {
            return true;
        }
        if (hasRole(authentication, "USER")) {
            return incident.getOwner() != null
                    && authentication.getName().equals(incident.getOwner().getEmail());
        }
        if (hasRole(authentication, "TECHNICIAN")) {
            return incident.getTechnician() != null
                    && authentication.getName().equals(incident.getTechnician().getEmail());
        }
        return false;
    }

    public boolean canViewInternalNotes(Incident incident, Authentication authentication) {
        if (hasRole(authentication, "ADMIN")) {
            return true;
        }
        return hasRole(authentication, "TECHNICIAN")
                && incident.getTechnician() != null
                && authentication.getName().equals(incident.getTechnician().getEmail());
    }

    public boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals("ROLE_" + role));
    }
}
