package com.jurisgames.cuotas

import java.util.Locale

/**
 * The app's words in the device's language: English, or Spanish (Argentina, "vos") when the device is set to Spanish.
 * Each English text is its own key; anything not in [ES] stays English. Placeholders are `{name}`.
 */
object Lang {
    @Volatile var spanish: Boolean = Locale.getDefault().language == "es"
}

fun tr(en: String): String = if (Lang.spanish) ES[en] ?: en else en

fun tr(en: String, vararg args: Pair<String, Any?>): String {
    var s = tr(en)
    for ((k, v) in args) s = s.replace("{$k}", v.toString())
    return s
}

val ES: Map<String, String> = mapOf(
    // shell and menu
    "Cuotas" to "Cuotas",
    "More options" to "Más opciones",
    "Compare" to "Comparar",
    "My installments" to "Mis cuotas",
    "Save a backup" to "Guardar una copia",
    "Restore from a backup" to "Recuperar desde una copia",
    "Cuotas backup {date}.txt" to "Copia de Cuotas {date}.txt",
    "Backup saved. It's a plain text file with your purchases, not encrypted." to
        "Copia guardada. Es un archivo de texto con tus compras, sin cifrar.",
    "Backup saved" to "Copia guardada",
    "Couldn't save it" to "No se pudo guardar",
    "That file isn't a Cuotas backup." to "Ese archivo no es una copia de Cuotas.",
    "Nothing new in that backup." to "Esa copia no tiene nada nuevo.",
    "Restored: 1 purchase added" to "Recuperado: se agregó 1 compra",
    "Restored: {n} purchases added" to "Recuperado: se agregaron {n} compras",
    "Send feedback" to "Enviar comentarios",
    "About" to "Acerca de",
    "About Cuotas" to "Acerca de Cuotas",
    "Close" to "Cerrar", "Undo" to "Deshacer", "Save" to "Guardar", "Cancel" to "Cancelar",
    "Source code" to "Código fuente", "Privacy" to "Privacidad",
    "Version {v}. Free and open source (Apache-2.0), no ads, no account. Your purchases stay on this phone. The comparison is an estimate: it depends on the monthly rate you write." to
        "Versión {v}. Gratis y de código abierto (Apache-2.0), sin anuncios, sin cuenta. Tus compras quedan en este teléfono. La comparación es una estimación: depende de la tasa mensual que escribas.",
    "Added to My installments: {name}" to "Anotada en Mis cuotas: {name}",
    // compare
    "Pay cash or in installments? Write both prices and how much you expect prices to go up each month." to
        "¿Contado o en cuotas? Escribí los dos precios y cuánto creés que van a subir los precios por mes.",
    "Cash" to "Contado",
    "Price" to "Precio",
    "% off" to "% de descuento",
    "Discount for paying cash (%)" to "Descuento por pagar contado (%)",
    "Cash price" to "Precio de contado",
    "Installments" to "Cuotas",
    "How many installments" to "Cantidad de cuotas",
    "Each installment" to "Valor de cada cuota",
    "Total in installments" to "Total en cuotas",
    "The first installment is paid today" to "La primera cuota se paga hoy",
    "With a credit card the first one usually comes with next month's statement: leave this off." to
        "Con tarjeta de crédito la primera suele venir en el resumen del mes que viene: dejalo apagado.",
    "Inflation" to "Inflación",
    "Expected monthly inflation (%)" to "Inflación mensual esperada (%)",
    "How much you expect prices to go up each month. If the money would sit in a fixed-term deposit or an account that pays interest, use its monthly rate instead (the annual rate divided by 12)." to
        "Cuánto creés que van a subir los precios por mes. Si la plata iría a un plazo fijo o a una cuenta remunerada, usá su tasa mensual (la TNA dividida por 12).",
    "Write how many installments, from 1 to {max}" to "Escribí cuántas cuotas, de 1 a {max}",
    "Write an amount, like {x}" to "Escribí un monto, por ejemplo {x}",
    "Write a discount from 0 to 99 %" to "Escribí un descuento de 0 a 99 %",
    "Write a monthly rate from 0 to 100 %" to "Escribí una tasa mensual de 0 a 100 %",
    "Fill in the four fields to see which is cheaper." to "Completá los cuatro campos para ver qué conviene.",
    "Installments are cheaper" to "Conviene en cuotas",
    "Paying cash is cheaper" to "Conviene pagar contado",
    "It comes out about the same" to "Da más o menos lo mismo",
    "You keep {x} in today's money by paying in installments." to "En cuotas te ahorrás {x} en plata de hoy.",
    "Paying cash saves {x} in today's money." to "Pagando contado te ahorrás {x} en plata de hoy.",
    "The difference is under {x}." to "La diferencia es menor a {x}.",
    "In today's money the installments are worth {pv}; cash is {cash}." to "En plata de hoy las cuotas valen {pv}; el contado es {cash}.",
    "1 installment of {c}." to "1 cuota de {c}.",
    "{n} installments of {c}: {total} in all." to "{n} cuotas de {c}: {total} en total.",
    "That is {p} more than cash." to "Es un {p} más que el contado.",
    "That is {p} less than cash." to "Es un {p} menos que el contado.",
    "The same as cash: no interest." to "Lo mismo que el contado: sin interés.",
    "Paying cash is cheaper even with very high inflation." to "El contado conviene aunque la inflación sea muy alta.",
    "Installments are cheaper at any inflation: they add up to no more than cash." to
        "Las cuotas convienen con cualquier inflación: no suman más que el contado.",
    "Installments are cheaper if prices go up more than {p} a month." to "Las cuotas convienen si los precios suben más de {p} por mes.",
    "An estimate: it depends on the rate you wrote." to "Es una estimación: depende de la tasa que escribiste.",
    "I bought it in installments: add to My installments" to "Lo compré en cuotas: anotarlo en Mis cuotas",
    "Clear the prices" to "Borrar los precios",
    // my installments
    "This month ({month})" to "Este mes ({month})",
    "Next month: {x}" to "El mes que viene: {x}",
    "Left to pay, this month included: {x}" to "Falta pagar, con este mes: {x}",
    "Nothing due from {month} on." to "Desde {month} no debés nada.",
    "Coming months" to "Próximos meses",
    "Add a purchase in installments" to "Agregar una compra en cuotas",
    "Write down what you're paying in installments to see what each month brings." to
        "Anotá lo que estás pagando en cuotas y vas a ver cuánto te toca cada mes.",
    "Deleted “{name}”" to "Se borró “{name}”",
    "Removed 1 finished purchase" to "Se quitó 1 compra terminada",
    "Removed {n} finished purchases" to "Se quitaron {n} compras terminadas",
    "Remove the finished ones" to "Quitar las terminadas",
    "Installment {k} of {n} this month" to "Cuota {k} de {n} este mes",
    "Starts in {month}" to "Empieza en {month}",
    "Finished in {month}" to "Terminó en {month}",
    "{c} a month" to "{c} por mes",
    "1 installment left" to "Falta 1 cuota",
    "{n} installments left" to "Faltan {n} cuotas",
    "Delete {what}" to "Borrar {what}",
    "Edit the purchase" to "Editar la compra",
    "What you bought" to "Qué compraste",
    "Write what you bought" to "Escribí qué compraste",
    "Month of the first installment" to "Mes de la primera cuota",
    "Previous month" to "Mes anterior",
    "Next month" to "Mes siguiente",
    "Already paying it? Pick the month of the first installment and the app counts which one you're on." to
        "¿Ya la estás pagando? Elegí el mes de la primera cuota y la app cuenta en cuál vas.",
    "Couldn't save it: the phone may be full." to "No se pudo guardar: puede que el teléfono esté lleno.",
    // feedback
    "Something isn't working" to "Algo no funciona", "An idea" to "Una idea", "Something else" to "Otra cosa",
    "Write a few words first." to "Escribí unas palabras primero.",
    "Sending…" to "Enviando…", "Send" to "Enviar",
    "It goes to the person who makes this app. Thanks for helping!" to "Le llega a quien hace esta app. ¡Gracias por ayudar!",
    "Your message" to "Tu mensaje",
    "What happened, or what would make it better?" to "¿Qué pasó, o qué la mejoraría?",
    "Your email, if you'd like an answer (optional)" to "Tu email, si querés una respuesta (opcional)",
    "Include technical details" to "Incluir detalles técnicos",
    "App version, system, and how many purchases are listed. Never their names or amounts." to
        "Versión de la app, sistema y cuántas compras hay anotadas. Nunca sus nombres ni montos.",
    "Hide what's sent" to "Ocultar lo que se envía", "See what's sent" to "Ver lo que se envía",
    "Thanks! Your message was sent." to "¡Gracias! Tu mensaje se envió.",
    "Too many reports from this network today. Please try again tomorrow, or write to hello@jurisgames.com." to
        "Demasiados mensajes desde esta red hoy. Probá de nuevo mañana, o escribí a hello@jurisgames.com.",
    "That email doesn't look right." to "Ese email no parece correcto.",
    "It couldn't be sent. Check your connection and try again, or write to hello@jurisgames.com." to
        "No se pudo enviar. Revisá tu conexión y probá de nuevo, o escribí a hello@jurisgames.com.",
)
