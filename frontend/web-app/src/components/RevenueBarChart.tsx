// [IMPORT] Recharts pieces. Each is a React component; together they describe the chart.
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import type { ProductStats } from '../api/analytics'
import { formatCompactPrice, formatPrice } from '../utils/format'

// [CONSTANT]s: one series → one color. The rest are recessive grays, so the bars carry the attention.
const SERIES_COLOR = '#257de0'
const AXIS_TEXT = '#6b7280'
const GRID_LINE = '#e5e7eb'
const HOVER_BAND = '#f3f4f6'

// [CONSTANT]s: geometry.
const ROW_HEIGHT = 36 // px per product
const BAR_THICKNESS = 18

// [FUNCTION] Long names would overlap the bars; the tooltip and the table show the full name.
function shorten(name: string): string {
    return name.length > 22 ? `${name.slice(0, 21)}…` : name
}

type RevenueBarChartProps = {
    data: ProductStats[]
    caption: string
}

// [COMPONENT]
export function RevenueBarChart({ data, caption }: RevenueBarChartProps) {
    // [VARIABLE] productId → name, for the axis labels and the tooltip title.
    const names = new Map(data.map((d) => [d.productId, d.productName]))
    const nameOf = (id: unknown) => names.get(String(id)) ?? ''

    // [VARIABLE] Grow with the number of rows (plus room for the bottom axis).
    const height = Math.max(120, data.length * ROW_HEIGHT + 40)

    return (
        // [JSX] <figure>/<figcaption>: the semantic HTML pair for "an illustration and its title".
        <figure className="chart">
            <figcaption className="chart__caption">{caption}</figcaption>

            {/* Screen readers get a one-line description; the exact numbers are in the table below the chart. */}
            <div role="img" aria-label={`${caption}: a bar chart of ${data.length} products. Exact values are in the table below.`}>
                {/* [COMPONENT] ResponsiveContainer measures its parent's width and redraws on resize. [BG-RESIZE 3] */}
                <ResponsiveContainer width="100%" height={height}>
                    {/* layout="vertical" = bars run HORIZONTALLY (categories stacked vertically). */}
                    <BarChart data={data} layout="vertical" margin={{ top: 4, right: 24, bottom: 4, left: 8 }}>
                        {/* Only vertical grid lines: they line up with the value axis. */}
                        <CartesianGrid horizontal={false} stroke={GRID_LINE} />

                        {/* The VALUE axis (bottom): compact money labels. */}
                        <XAxis
                            type="number"
                            tickFormatter={(value: number) => formatCompactPrice(value)}
                            tick={{ fill: AXIS_TEXT, fontSize: 12 }}
                            axisLine={false}
                            tickLine={false}
                        />

                        {/* The CATEGORY axis (left): one row per productId, labeled with the (shortened) name. */}
                        <YAxis
                            type="category"
                            dataKey="productId"
                            width={170}
                            tickFormatter={(id) => shorten(nameOf(id))}
                            tick={{ fill: AXIS_TEXT, fontSize: 12 }}
                            axisLine={false}
                            tickLine={false}
                        />

                        {/* Hover: a light band behind the row, and a box with the full name and the exact amount. */}
                        <Tooltip
                            cursor={{ fill: HOVER_BAND }}
                            labelFormatter={(id) => nameOf(id)}
                            formatter={(value) => [formatPrice(Number(value)), 'Revenue']}
                        />

                        {/* The bars. radius = rounded corners on the END of each bar only (top-left, top-right,
                bottom-right, bottom-left), so they stay square against the baseline. */}
                        <Bar dataKey="revenue" fill={SERIES_COLOR} barSize={BAR_THICKNESS} radius={[0, 4, 4, 0]} />
                    </BarChart>
                </ResponsiveContainer>
            </div>
        </figure>
    )
}