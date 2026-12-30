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
package fr.paris.lutece.plugins.appointment.modules.resource.service.workflow;

import java.sql.Statement;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.appointment.modules.resource.business.AppointmentFormResourceType;
import fr.paris.lutece.plugins.appointment.modules.resource.business.AppointmentFormResourceTypeHome;
import fr.paris.lutece.plugins.appointment.modules.resource.business.AppointmentResourceHome;
import fr.paris.lutece.plugins.appointment.modules.resource.business.workflow.SetAppointmentResourceHistoryHome;
import fr.paris.lutece.plugins.appointment.modules.resource.business.workflow.TaskSetAppointmentResourceConfig;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import fr.paris.lutece.util.sql.DAOUtil;

/**
 * The resource "administrator in charge" of an appointment only writes the administrator of the appointment
 */
public class TaskSetAppointmentResourceMeanwhileTest extends AbstractAppointmentChangedMeanwhileTest
{
    private static final int ID_ADMIN = 7;
    private static final String SQL_INSERT_RESOURCE_HISTORY = "INSERT INTO workflow_resource_history ( id_resource, resource_type ) VALUES ( ?, ? )";
    private static final String SQL_DELETE_RESOURCE_HISTORY = "DELETE FROM workflow_resource_history WHERE id_history = ?";

    private AppointmentFormResourceType _resourceType;
    private int _nIdHistory;

    @BeforeEach
    public void createResourceType( )
    {
        _resourceType = new AppointmentFormResourceType( );
        _resourceType.setIdAppointmentForm( _nIdForm );
        _resourceType.setResourceTypeName( "administrator" );
        _resourceType.setDescription( "administrator" );
        _resourceType.setIsAppointmentAdminUser( true );
        AppointmentFormResourceTypeHome.insert( _resourceType );
        // the history of the task references the history of the workflow
        try ( DAOUtil daoUtil = new DAOUtil( SQL_INSERT_RESOURCE_HISTORY, Statement.RETURN_GENERATED_KEYS ) )
        {
            daoUtil.setInt( 1, _nIdAppointment );
            daoUtil.setString( 2, "meanwhile" );
            daoUtil.executeUpdate( );
            assertTrue( daoUtil.nextGeneratedKey( ) );
            _nIdHistory = daoUtil.getGeneratedKeyInt( 1 );
        }
    }

    /** Before the removal of the form by the parent class */
    @AfterEach
    public void removeResourceType( )
    {
        SetAppointmentResourceHistoryHome.deleteByIdAppointment( _nIdAppointment );
        AppointmentResourceHome.deleteByIdAppointment( _nIdAppointment );
        AppointmentFormResourceTypeHome.remove( _resourceType.getId( ) );
        try ( DAOUtil daoUtil = new DAOUtil( SQL_DELETE_RESOURCE_HISTORY ) )
        {
            daoUtil.setInt( 1, _nIdHistory );
            daoUtil.executeUpdate( );
        }
    }

    @Test
    public void testCancelledAppointment( )
    {
        runWhileCancelled( this::setResource );
    }

    @Test
    public void testRemindedAppointment( )
    {
        runWhileReminded( this::setResource );
        assertAdministrator( );
    }

    /** Nothing changes meanwhile: the administrator is written */
    @Test
    public void testAdministratorIsWritten( )
    {
        setResource( );
        assertAdministrator( );
    }

    private void setResource( )
    {
        TaskSetAppointmentResourceConfig config = new TaskSetAppointmentResourceConfig( );
        config.setIdFormResourceType( _resourceType.getId( ) );
        TaskSetAppointmentResource task = new TaskSetAppointmentResource( );
        setService( TaskSetAppointmentResource.class, task, "_resourceHistoryService", history( _nIdHistory ) );
        setService( TaskSetAppointmentResource.class, task, "_taskSetAppointmentResourceConfigService", config );
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.addParameter( "idResource_" + _resourceType.getId( ), String.valueOf( ID_ADMIN ) );
        task.processTask( _nIdHistory, request, Locale.FRENCH );
    }

    private void assertAdministrator( )
    {
        assertEquals( ID_ADMIN, stored( ).getIdAdminUser( ) );
        assertEquals( 11, stored( ).getIdActionCancelled( ) );
        assertEquals( 12, stored( ).getIdActionReported( ) );
    }
}
