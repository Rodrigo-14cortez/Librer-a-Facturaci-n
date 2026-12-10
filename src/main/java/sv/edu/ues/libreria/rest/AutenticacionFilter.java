package sv.edu.ues.libreria.rest;

import jakarta.annotation.Priority;
import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import sv.edu.ues.libreria.control.AutenticacionService;
import sv.edu.ues.libreria.control.ConsultaLocal;
import sv.edu.ues.libreria.control.ModoDatos;
import sv.edu.ues.libreria.control.UsuarioAutenticado;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;
import java.lang.reflect.AnnotatedElement;
import java.security.Principal;
import java.util.Arrays;
import java.util.Map;

@ApplicationScoped
@Provider
@Priority(1000)
public class AutenticacionFilter implements ContainerRequestFilter {
    @Context
    ResourceInfo recurso;
    @Context
    HttpServletRequest servletRequest;
    @Inject
    AutenticacionService autenticacion;
    @Inject
    ConsultaLocal perfil;
    @Inject
    ModoDatos accesoLocal;

    @Override
    public void filter(ContainerRequestContext solicitud) {
        String metodo = solicitud.getMethod();
        if ("OPTIONS".equals(metodo)) {
            return;
        }
        boolean local = perfil.habilitada();
        if (local && (servletRequest.isSecure() || !perfil.peticionLocal(servletRequest))) {
            throw new ApiException(403, "El acceso de desarrollo requiere una conexión HTTP directa desde loopback");
        }
        AnnotatedElement acceso = recurso.getResourceMethod();
        if (!acceso.isAnnotationPresent(DenyAll.class) && !acceso.isAnnotationPresent(PermitAll.class)
            && !acceso.isAnnotationPresent(RolesAllowed.class)) {
            acceso = recurso.getResourceClass();
        }
        if (acceso.isAnnotationPresent(PermitAll.class)) {
            return;
        }
        RolesAllowed roles = acceso.getAnnotation(RolesAllowed.class);
        if (acceso.isAnnotationPresent(DenyAll.class) || roles == null) {
            throw new ApiException(403, "Acceso denegado");
        }

        if (local) {
            if (!"GET".equals(metodo) && !"HEAD".equals(metodo)) {
                accesoLocal.exigirEscrituraRestLocal();
            }
            return;
        }

        boolean segura = solicitud.getSecurityContext().isSecure();
        if (!segura) {
            throw new ApiException(403, "Se requiere HTTPS para autenticar");
        }
        UsuarioAutenticado usuario = autenticacion.autenticarBasic(solicitud.getHeaderString("Authorization"));
        if (usuario == null) {
            solicitud.abortWith(Response.status(401).header("WWW-Authenticate", AutenticacionService.DESAFIO)
                .entity(new DefaultError(401, "Credenciales inválidas", Map.of())).type("application/json").build());
            return;
        }
        if (!Arrays.asList(roles.value()).contains(usuario.rol())) {
            throw new ApiException(403, "Permisos insuficientes");
        }
        servletRequest.setAttribute(UsuarioAutenticado.ATRIBUTO, usuario);
        solicitud.setSecurityContext(new SecurityContext() {
            @Override
            public Principal getUserPrincipal() {
                return usuario;
            }

            @Override
            public boolean isUserInRole(String rol) {
                return usuario.rol().equals(rol);
            }

            @Override
            public boolean isSecure() {
                return segura;
            }

            @Override
            public String getAuthenticationScheme() {
                return BASIC_AUTH;
            }
        });
    }
}
