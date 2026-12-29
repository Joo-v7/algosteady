const currentYear = new Date().getFullYear()

export default function SiteFooter() {
    return (
        <footer className="workspace-footer">
            <span>
                © {currentYear} AlgoSteady · Built by{' '}
                <a href="https://github.com/Joo-v7" target="_blank" rel="noopener noreferrer">Joo</a>
            </span>
        </footer>
    )
}
