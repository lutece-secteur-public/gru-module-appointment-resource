/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.appointment.modules.resource.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.appointment.business.form.Form;
import fr.paris.lutece.plugins.appointment.business.form.FormHome;
import fr.paris.lutece.plugins.appointment.business.slot.Slot;
import fr.paris.lutece.plugins.appointment.modules.resource.business.calendar.CalendarAppointmentResourceDTO;
import fr.paris.lutece.plugins.appointment.service.AppointmentResourceIdService;
import fr.paris.lutece.plugins.appointment.web.dto.AppointmentDTO;
import fr.paris.lutece.plugins.resource.business.IResource;
import fr.paris.lutece.portal.business.rbac.RBAC;
import fr.paris.lutece.portal.business.rbac.RBACHome;
import fr.paris.lutece.portal.business.rbac.RBACRole;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * The calendar of a resource describes the appointments the user can open, form by form
 */
public class AppointmentResourceCalendarAccessTest extends LuteceTestCase
{
    private static final String ROLE = "appointment_resource_access_test";

    private final List<Integer> _listIdForm = new ArrayList<>( );
    private final List<Integer> _listIdRbac = new ArrayList<>( );

    @AfterEach
    public void removeData( )
    {
        _listIdRbac.forEach( RBACHome::remove );
        _listIdForm.forEach( FormHome::delete );
    }

    /**
     * A resource serves several forms: each one has its own permission and its own workgroup
     */
    @Test
    public void testAppointmentsAreCheckedFormByForm( )
    {
        AdminUser user = new AdminUser( );
        user.setRoles( Map.of( ROLE, new RBACRole( ROLE, ROLE ) ) );

        assertTrue( AppointmentResourceJspBean.canViewAppointments( createForm( null, AppointmentResourceIdService.PERMISSION_VIEW_APPOINTMENT ), user ) );
        assertFalse( AppointmentResourceJspBean.canViewAppointments( createForm( null, AppointmentResourceIdService.PERMISSION_VIEW_FORM ), user ) );
        assertFalse( AppointmentResourceJspBean.canViewAppointments(
                createForm( "appointment_resource_other", AppointmentResourceIdService.PERMISSION_VIEW_APPOINTMENT ), user ) );
        assertFalse( AppointmentResourceJspBean.canViewAppointments( -1, user ), "unknown form" );
    }

    /**
     * The own calendar is the one of the connected user only, not the one of a colleague nor of a resource with the same id
     */
    @Test
    public void testOwnCalendar( )
    {
        AdminUser user = new AdminUser( );
        user.setUserId( 7 );

        assertTrue( AppointmentResourceJspBean.isOwnCalendar( resource( "7", AdminUser.RESOURCE_TYPE ), user ) );
        assertFalse( AppointmentResourceJspBean.isOwnCalendar( resource( "8", AdminUser.RESOURCE_TYPE ), user ) );
        assertFalse( AppointmentResourceJspBean.isOwnCalendar( resource( "7", "room" ), user ) );
    }

    /**
     * An appointment that cannot be opened keeps its hours only
     */
    @Test
    public void testAppointmentOfTheCalendar( )
    {
        AppointmentDTO appointment = new AppointmentDTO( );
        appointment.setIdAppointment( 5678 );
        appointment.setIdForm( 1234 );
        appointment.setLastName( "Dupont" );
        appointment.setFirstName( "Jean" );
        appointment.setEmail( "resource.access@test.fr" );
        Slot slot = new Slot( );
        slot.setStartingDateTime( LocalDateTime.of( 2026, 11, 10, 9, 0 ) );
        slot.setEndingDateTime( LocalDateTime.of( 2026, 11, 10, 9, 30 ) );
        appointment.addSlot( slot );
        appointment.setStartingDateTime( slot.getStartingDateTime( ) );
        appointment.setEndingDateTime( slot.getEndingDateTime( ) );

        CalendarAppointmentResourceDTO busy = AppointmentResourceJspBean.getCalendarAppointment( appointment, Locale.ENGLISH, false );

        assertEquals( "Busy", busy.getAppointmentDescription( ) );
        assertEquals( 0, busy.getIdApppointment( ) );
        assertEquals( 0, busy.getIdForm( ) );
        assertEquals( 9, busy.getStartingHour( ) );
        assertEquals( 30, busy.getDuration( ) );
    }

    private int createForm( String strWorkgroup, String strPermission )
    {
        Form form = new Form( );
        form.setTitle( "Resource access test" );
        form.setDescription( "Resource access test" );
        form.setWorkgroup( strWorkgroup );
        int nIdForm = FormHome.create( form ).getIdForm( );
        _listIdForm.add( nIdForm );
        RBAC rbac = new RBAC( );
        rbac.setRoleKey( ROLE );
        rbac.setResourceTypeKey( Form.RESOURCE_TYPE );
        rbac.setResourceId( String.valueOf( nIdForm ) );
        rbac.setPermissionKey( strPermission );
        _listIdRbac.add( RBACHome.create( rbac ).getRBACId( ) );
        return nIdForm;
    }

    private static IResource resource( String strId, String strType )
    {
        return (IResource) java.lang.reflect.Proxy.newProxyInstance( IResource.class.getClassLoader( ), new Class<?> [ ] {
                IResource.class
        }, ( proxy, method, args ) -> "getIdResource".equals( method.getName( ) ) ? strId : "getResourceType".equals( method.getName( ) ) ? strType : null );
    }
}
