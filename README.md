# gru-module-appointment-resource
Module for the managment of the resources attached to the appointments

The calendar of a resource describes the appointments (name and e-mail of the user, link) of the forms on which the administrator has the permission "View an appointment". The other appointments are shown as busy. An administrator sees the description of every appointment in their own calendar.

The workflow task that sets a resource also sets the administrator in charge of the appointment, when the resource type says so. It only writes this value: an appointment that is cancelled while the action runs stays cancelled, and its places stay free.
