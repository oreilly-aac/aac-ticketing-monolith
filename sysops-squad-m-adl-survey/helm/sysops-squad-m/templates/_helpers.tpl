{{/*
Chart name and fullname, following the usual Helm conventions.
*/}}
{{- define "sysops.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "sysops.fullname" -}}
{{- if .Values.fullnameOverride -}}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" -}}
{{- else -}}
{{- $name := default .Chart.Name .Values.nameOverride -}}
{{- if contains $name .Release.Name -}}
{{- .Release.Name | trunc 63 | trimSuffix "-" -}}
{{- else -}}
{{- printf "%s-%s" .Release.Name $name | trunc 63 | trimSuffix "-" -}}
{{- end -}}
{{- end -}}
{{- end -}}

{{- define "sysops.chart" -}}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{/*
Common labels shared by every object.
*/}}
{{- define "sysops.labels" -}}
helm.sh/chart: {{ include "sysops.chart" . }}
app.kubernetes.io/name: {{ include "sysops.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/version: {{ .Values.image.tag | default .Chart.AppVersion | quote }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end -}}

{{/*
Selector labels. Each workload carries a distinct app.kubernetes.io/component, so no Service
ever selects another workload's pods. Usage: include "sysops.selectorLabels" (dict "root" . "component" "app")
*/}}
{{- define "sysops.selectorLabels" -}}
app.kubernetes.io/name: {{ include "sysops.name" .root }}
app.kubernetes.io/instance: {{ .root.Release.Name }}
app.kubernetes.io/component: {{ .component }}
{{- end -}}

{{/*
Resource names of the companion workloads.
*/}}
{{- define "sysops.postgresql.fullname" -}}
{{- printf "%s-postgresql" (include "sysops.fullname" .) | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{- define "sysops.mailpit.fullname" -}}
{{- printf "%s-mailpit" (include "sysops.fullname" .) | trunc 63 | trimSuffix "-" -}}
{{- end -}}

{{/*
Database connection facts, whether the chart installs PostgreSQL or an external one is used.
*/}}
{{- define "sysops.db.host" -}}
{{- if .Values.postgresql.enabled -}}
{{ include "sysops.postgresql.fullname" . }}
{{- else -}}
{{ required "postgresql.external.host is required when postgresql.enabled=false" .Values.postgresql.external.host }}
{{- end -}}
{{- end -}}

{{- define "sysops.db.port" -}}
{{- if .Values.postgresql.enabled -}}5432{{- else -}}{{ .Values.postgresql.external.port }}{{- end -}}
{{- end -}}

{{- define "sysops.db.database" -}}
{{- if .Values.postgresql.enabled -}}{{ .Values.postgresql.database }}{{- else -}}{{ .Values.postgresql.external.database }}{{- end -}}
{{- end -}}

{{- define "sysops.db.username" -}}
{{- if .Values.postgresql.enabled -}}{{ .Values.postgresql.username }}{{- else -}}{{ .Values.postgresql.external.username }}{{- end -}}
{{- end -}}

{{- define "sysops.db.password" -}}
{{- if .Values.postgresql.enabled -}}{{ .Values.postgresql.password }}{{- else -}}{{ .Values.postgresql.external.password }}{{- end -}}
{{- end -}}

{{/*
SMTP facts: the chart's Mailpit, an external server, or nothing (log stub).
*/}}
{{- define "sysops.mail.mode" -}}
{{- if or .Values.mail.enabled .Values.mail.external.host -}}smtp{{- else -}}log{{- end -}}
{{- end -}}

{{- define "sysops.mail.host" -}}
{{- if .Values.mail.enabled -}}{{ include "sysops.mailpit.fullname" . }}{{- else -}}{{ .Values.mail.external.host }}{{- end -}}
{{- end -}}

{{- define "sysops.mail.port" -}}
{{- if .Values.mail.enabled -}}{{ .Values.mail.smtpPort }}{{- else -}}{{ .Values.mail.external.port }}{{- end -}}
{{- end -}}
