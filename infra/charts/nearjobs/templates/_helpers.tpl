{{/*
Common labels and helpers for the NearJobs chart.
*/}}
{{- define "nearjobs.fullname" -}}
{{- printf "%s" .Release.Name -}}
{{- end -}}

{{- define "nearjobs.labels" -}}
app.kubernetes.io/name: nearjobs
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
helm.sh/chart: {{ .Chart.Name }}-{{ .Chart.Version }}
{{- end -}}
