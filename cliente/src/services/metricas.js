import { apiRequest } from './api'

function query(filtros = {}) {
    const valores = new URLSearchParams()

    Object.entries(filtros).forEach(([clave, valor]) => {
        if (valor !== '' && valor !== null && valor !== undefined) {
            valores.set(clave, String(valor))
        }
    })

    const texto = valores.toString()
    return texto ? `?${texto}` : ''
}

const XLSX = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'

export const obtenerMetricas = (filtros) =>
    apiRequest(`/metricas/solicitudes${query(filtros)}`)

export const descargarReporte = (formato, filtros) =>
    apiRequest(`/metricas/solicitudes/${formato}${query(filtros)}`, {
        responseType: 'blob',
        accept: formato === 'excel' ? XLSX : 'application/pdf',
    })
