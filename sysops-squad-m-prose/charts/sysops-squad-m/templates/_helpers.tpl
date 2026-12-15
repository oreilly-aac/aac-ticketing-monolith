{{/*
Chart name.
*/}}
{{- define "sysops.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Fully qualified app name (release-chart unless the release already contains the chart name).
*/}}
{{- define "sysops.fullname" -}}
{{- if .Values.fullnameOverride }}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- $name := default .Chart.Name .Values.nameOverride }}
{{- if contains $name .Release.Name }}
{{- .Release.Name | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- printf "%s-%s" .Release.Name $name | trunc 63 | trimSuffix "-" }}
{{- end }}
{{- end }}
{{- end }}

{{- define "sysops.chart" -}}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Common labels shared by every object. Pass a dict: (dict "root" $ "component" "app")
*/}}
{{- define "sysops.labels" -}}
helm.sh/chart: {{ include "sysops.chart" .root }}
{{ include "sysops.selectorLabels" . }}
app.kubernetes.io/version: {{ .root.Chart.AppVersion | quote }}
app.kubernetes.io/managed-by: {{ .root.Release.Service }}
{{- end }}

{{/*
Selector labels. The component label is what keeps each workload's Service
bound to its own pods only. Pass a dict: (dict "root" $ "component" "app")
*/}}
{{- define "sysops.selectorLabels" -}}
app.kubernetes.io/name: {{ include "sysops.name" .root }}
app.kubernetes.io/instance: {{ .root.Release.Name }}
app.kubernetes.io/component: {{ .component }}
{{- end }}

{{- define "sysops.serviceAccountName" -}}
{{- if .Values.serviceAccount.create }}
{{- default (include "sysops.fullname" .) .Values.serviceAccount.name }}
{{- else }}
{{- default "default" .Values.serviceAccount.name }}
{{- end }}
{{- end }}

{{/*
Application image reference.
*/}}
{{- define "sysops.image" -}}
{{- printf "%s:%s" .Values.image.repository (.Values.image.tag | default "latest") }}
{{- end }}

{{/*
Names of the sibling workloads.
*/}}
{{- define "sysops.postgresql.fullname" -}}
{{- printf "%s-postgresql" (include "sysops.fullname" .) | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "sysops.mailpit.fullname" -}}
{{- printf "%s-mailpit" (include "sysops.fullname" .) | trunc 63 | trimSuffix "-" }}
{{- end }}

{{/*
Database connection details, resolved from the bundled PostgreSQL or externalDatabase.
*/}}
{{- define "sysops.database.host" -}}
{{- if .Values.postgresql.enabled }}
{{- include "sysops.postgresql.fullname" . }}
{{- else }}
{{- required "externalDatabase.host is required when postgresql.enabled is false" .Values.externalDatabase.host }}
{{- end }}
{{- end }}

{{- define "sysops.database.port" -}}
{{- if .Values.postgresql.enabled }}5432{{ else }}{{ .Values.externalDatabase.port }}{{ end }}
{{- end }}

{{- define "sysops.database.secretName" -}}
{{- if .Values.postgresql.enabled }}
{{- .Values.postgresql.auth.existingSecret | default (include "sysops.postgresql.fullname" .) }}
{{- else }}
{{- .Values.externalDatabase.existingSecret | default (printf "%s-database" (include "sysops.fullname" .)) }}
{{- end }}
{{- end }}
