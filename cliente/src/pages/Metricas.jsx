import { useCallback, useEffect, useState } from 'react'
import { obtenerMetricas, descargarReporte } from '../services/metricas'
import { listarTipos } from '../services/solicitudes'
import { ESTADOS, mensajeDe } from '../utils/formato'
import Aviso from '../components/Aviso'
import GraficoBarras from '../components/GraficoBarras'

const FILTROS_VACIOS = {
    desde: '',
    hasta: '',
    estado: '',
    tipoSolicitudId: ''
}

export default function Metricas() {
    const [filtros, setFiltros] = useState(FILTROS_VACIOS)
    const [datos, setDatos] = useState(null)
    const [tipos, setTipos] = useState([])
    const [cargando, setCargando] = useState(true)
    const [descargando, setDescargando] = useState('')
    const [error, setError] = useState('')

    const consultar = useCallback(async (filtrosActuales) => {
        setCargando(true)
        setError('')
        try {
            setDatos(await obtenerMetricas(filtrosActuales))
        } catch (err) {
            setError(mensajeDe(err))
        } finally {
            setCargando(false)
        }
    }, [])

    useEffect(() => {
        let activo = true

        obtenerMetricas(FILTROS_VACIOS)
            .then(resumen => {
                if (activo) setDatos(resumen)
            })
            .catch(err => {
                if (activo) setError(mensajeDe(err))
            })
            .finally(() => {
                if (activo) setCargando(false)
            })

        listarTipos()
            .then(lista => {
                if (activo) setTipos(Array.isArray(lista) ? lista : [])
            })
            .catch(() => {})

        return () => { activo = false }
    }, [])

    const cambiar = (campo) => (evento) =>
        setFiltros(previos => ({
            ...previos,
            [campo]: evento.target.value
        }))

    function aplicar(evento) {
        evento.preventDefault()

        if (filtros.desde && filtros.hasta &&
            filtros.desde > filtros.hasta) {
            setError('La fecha "Desde" no puede ser posterior a "Hasta".')
            return
        }

        consultar(filtros)
    }

    function limpiar() {
        setFiltros(FILTROS_VACIOS)
        consultar(FILTROS_VACIOS)
    }

    async function descargar(formato) {
        setError('')
        setDescargando(formato)

        try {
            const blob = await descargarReporte(formato, filtros)
            const enlace = document.createElement('a')
            const url = URL.createObjectURL(blob)

            enlace.href = url
            enlace.download = `reporte_solicitudes.${formato === 'excel' ? 'xlsx' : 'pdf'}`

            document.body.appendChild(enlace)
            enlace.click()
            enlace.remove()

            setTimeout(() => URL.revokeObjectURL(url), 1000)
        } catch (err) {
            setError(mensajeDe(err))
        } finally {
            setDescargando('')
        }
    }

    return (
        <div className="rh-bloque">
            <h1 className="rh-titulo">Métricas de solicitudes</h1>

            <p className="rh-subtitulo">
                {datos?.alcance === 'MI_DEPARTAMENTO'
                    ? 'Solicitudes de tu departamento.'
                    : 'Solicitudes de toda la empresa.'}
            </p>

            <Aviso>{error}</Aviso>

            <form className="cliente-metricas-filtros" onSubmit={aplicar}>
                <label className="rh-campo">
                    Desde
                    <input
                        type="date"
                        value={filtros.desde}
                        onChange={cambiar('desde')}
                    />
                </label>

                <label className="rh-campo">
                    Hasta
                    <input
                        type="date"
                        value={filtros.hasta}
                        onChange={cambiar('hasta')}
                    />
                </label>

                <label className="rh-campo">
                    Estado
                    <select
                        value={filtros.estado}
                        onChange={cambiar('estado')}
                    >
                        <option value="">Todos</option>
                        {ESTADOS.map(estado => (
                            <option key={estado} value={estado}>
                                {estado}
                            </option>
                        ))}
                    </select>
                </label>

                <label className="rh-campo">
                    Tipo
                    <select
                        value={filtros.tipoSolicitudId}
                        onChange={cambiar('tipoSolicitudId')}
                    >
                        <option value="">Todos</option>
                        {tipos.map(tipo => (
                            <option key={tipo.id} value={tipo.id}>
                                {tipo.nombre}
                            </option>
                        ))}
                    </select>
                </label>

                <div className="cliente-metricas-botones">
                    <button
                        className="rh-btn-pdf"
                        type="submit"
                        disabled={cargando}
                    >
                        Aplicar
                    </button>

                    <button
                        className="rh-btn-pdf"
                        type="button"
                        disabled={cargando}
                        onClick={limpiar}
                    >
                        Limpiar
                    </button>
                </div>
            </form>

            {cargando && !datos ? (
                <div className="rh-vacio">Cargando métricas…</div>
            ) : datos && (
                <>
                    <div className="rh-tiles">
                        <div className="rh-tile">
                            <div className="rh-tile-etq">Solicitudes</div>
                            <div className="rh-tile-num">{datos.total}</div>
                            <div className="rh-tile-pie">Con los filtros actuales</div>
                        </div>

                        <div className="rh-tile">
                            <div className="rh-tile-etq">Días aprobados</div>
                            <div className="rh-tile-num">{datos.diasAprobados}</div>
                            <div className="rh-tile-pie">
                                Suma de las solicitudes aprobadas
                            </div>
                        </div>
                    </div>

                    <div className="cliente-metricas-descargas">
                        <button
                            className="rh-btn-pdf"
                            type="button"
                            disabled={Boolean(descargando)}
                            onClick={() => descargar('pdf')}
                        >
                            {descargando === 'pdf'
                                ? 'Generando…'
                                : 'Descargar PDF'}
                        </button>

                        <button
                            className="rh-btn-pdf"
                            type="button"
                            disabled={Boolean(descargando)}
                            onClick={() => descargar('excel')}
                        >
                            {descargando === 'excel'
                                ? 'Generando…'
                                : 'Descargar Excel'}
                        </button>
                    </div>

                    <div className="cliente-metricas-graficos">
                        <GraficoBarras
                            titulo="Solicitudes por estado"
                            datos={datos.porEstado}
                        />
                        <GraficoBarras
                            titulo="Solicitudes por tipo"
                            datos={datos.porTipo}
                        />
                        <GraficoBarras
                            titulo="Solicitudes por mes de inicio"
                            datos={datos.porMes}
                        />
                    </div>
                </>
            )}
        </div>
    )
}
