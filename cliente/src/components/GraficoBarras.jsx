export default function GraficoBarras({ titulo, datos }) {
    const maximo = Math.max(1, ...datos.map(d => d.cantidad))
    const alto = 26
    const ancho = 520
    const margenIzq = 150

    return (
        <figure className="cliente-grafico">
            <figcaption className="rh-h2">{titulo}</figcaption>

            {datos.length === 0 ? (
                <div className="rh-vacio">Sin datos para mostrar.</div>
            ) : (
                <svg
                    viewBox={`0 0 ${ancho} ${datos.length * alto + 4}`}
                    role="img"
                    aria-label={titulo}
                    className="cliente-grafico-svg"
                >
                    {datos.map((d, i) => {
                        const largo = ((ancho - margenIzq - 40) * d.cantidad) / maximo

                        return (
                            <g key={d.etiqueta} transform={`translate(0 ${i * alto})`}>
                                <text x="0" y="17" fontSize="12" fill="#333">
                                    {d.etiqueta}
                                </text>
                                <rect
                                    x={margenIzq}
                                    y="4"
                                    width={Math.max(largo, 1)}
                                    height="16"
                                    rx="3"
                                    fill="#2e6fba"
                                />
                                <text
                                    x={margenIzq + Math.max(largo, 1) + 6}
                                    y="17"
                                    fontSize="12"
                                    fill="#333"
                                >
                                    {d.cantidad}
                                </text>
                            </g>
                        )
                    })}
                </svg>
            )}
        </figure>
    )
}
